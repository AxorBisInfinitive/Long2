package love.crysh.long2.integrals;

import java.util.Objects;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.util.interfaces.IntegralMath;

/** 位宽为 128-bit 的不可变有符号补码整数，以两个 long 保存完整位模式。 */
public final class Int128 implements Integral<Int128>, IntegralMath<Int128> {
    public static final Format FORMAT = new Format(128);
    public static final Int128 MAX_VALUE = new Int128(Long.MAX_VALUE, -1L);
    public static final Int128 MIN_VALUE = new Int128(Long.MIN_VALUE, 0L);
    public static final Int128 ZERO = new Int128(0L, 0L);
    public static final Int128 ONE = new Int128(0L, 1L);

    private final long l0;
    private final long l1;

    private Int128(long value) {
        this(value >> 63, value);
    }

    private Int128(long high, long low) {
        this.l0 = high;
        this.l1 = low;
    }

    private Int128(boolean negative, long magnitudeHigh, long magnitudeLow) {
        if (negative) {
            long low = -magnitudeLow;
            this.l0 = ~magnitudeHigh + (magnitudeLow == 0 ? 1L : 0L);
            this.l1 = low;
        } else {
            this.l0 = magnitudeHigh;
            this.l1 = magnitudeLow;
        }
    }

    /** 将有符号 long 符号扩展到 128 位。 */
    public static Int128 of(long value) {
        return new Int128(value);
    }

    /** 按高组、低组拼接完整 128 位原始补码位模式。 */
    public static Int128 of(long high, long low) {
        return new Int128(high, low);
    }

    /**
     * 按大端序读取恰好两个 long，不持有输入数组。
     *
     * @throws NullPointerException 数组为 null
     * @throws IllegalArgumentException 数组长度不等于 2
     */
    public static Int128 of(long[] longs) {
        Objects.requireNonNull(longs);
        if (longs.length != 2) {
            throw new IllegalArgumentException("longs must contain exactly 2 elements");
        }
        return new Int128(longs[0], longs[1]);
    }

    /**
     * 从恰好 16 字节的大端序补码原始位模式恢复整数。
     *
     * @throws NullPointerException 数组为 null
     * @throws IllegalArgumentException 数组长度不等于 16
     */
    public static Int128 of(byte[] bytes) {
        Objects.requireNonNull(bytes);
        if (bytes.length != 16) {
            throw new IllegalArgumentException("bytes must contain exactly 16 elements");
        }
        return new Int128(readRawLong(bytes, 0), readRawLong(bytes, 8));
    }

    private static long readRawLong(byte[] bytes, int offset) {
        long word = 0;
        for (int index = 0; index < 8; index++) {
            word = (word << 8) | (bytes[offset + index] & 0xffL);
        }
        return word;
    }

    @Override
    public byte[] toBytes() {
        byte[] result = new byte[16];
        for (int group = 0; group < 2; group++) {
            long word = getLong(group);
            for (int index = 0; index < 8; index++) {
                result[group * 8 + index] = (byte) (word >>> (56 - index * 8));
            }
        }
        return result;
    }

    /** float 的有限值可由 double 精确表示。 */
    public static Int128 of(float value) {
        return of((double) value);
    }

    /**
     * 将 double 向零截断为整数，越界时钳制到当前位宽的对应极值。
     * NaN 转为零，正负无穷分别转为最大值和最小值。
     */
    public static Int128 of(double value) {
        long raw = Double.doubleToRawLongBits(value);
        int encodedExponent = (int) ((raw >>> 52) & 0x7ff);
        long fraction = raw & 0x000f_ffff_ffff_ffffL;
        boolean negative = raw < 0;

        if (encodedExponent == 0x7ff) {
            if (fraction != 0) {
                return ZERO;
            }
            return negative ? MIN_VALUE : MAX_VALUE;
        }
        if (encodedExponent == 0) {
            return ZERO;
        }

        int exponent = encodedExponent - 1023;
        if (exponent < 0) {
            return ZERO;
        }
        if (exponent >= 127) {
            return negative ? MIN_VALUE : MAX_VALUE;
        }

        long significand = (1L << 52) | fraction;
        long magnitudeHigh = 0;
        long magnitudeLow;
        if (exponent <= 52) {
            magnitudeLow = significand >>> (52 - exponent);
        } else {
            int shift = exponent - 52;
            if (shift < 64) {
                magnitudeLow = significand << shift;
                magnitudeHigh = significand >>> (64 - shift);
            } else {
                magnitudeLow = 0;
                magnitudeHigh = significand << (shift - 64);
            }
        }
        return new Int128(negative, magnitudeHigh, magnitudeLow);
    }

    /** 返回绝对值，最小值按定宽取负后仍为最小值。 */
    public static Int128 abs(Int128 value) {
        Objects.requireNonNull(value);
        return value.isNegative() ? value.negate() : value;
    }

    /** 返回较大的参数，数值相等时返回 a。 */
    public static Int128 max(Int128 a, Int128 b) {
        Objects.requireNonNull(a);
        Objects.requireNonNull(b);
        return a.compareTo(b) >= 0 ? a : b;
    }

    /** 返回较小的参数，数值相等时返回 a。 */
    public static Int128 min(Int128 a, Int128 b) {
        Objects.requireNonNull(a);
        Objects.requireNonNull(b);
        return a.compareTo(b) <= 0 ? a : b;
    }

    /** 按 {@link IntegralMath#ofFloor(double)} 向负无穷取整并钳制到当前位宽。 */
    public static Int128 ofFloor(double value) {
        return of(Math.floor(value));
    }

    /** 按 {@link IntegralMath#ofFloor(Binary)} 从精确源数值向负无穷取整并钳制到当前位宽。 */
    public static Int128 ofFloor(Binary<?> value) {
        Objects.requireNonNull(value);
        Int128 truncated = of(value);
        if (!value.signBit() || !value.isFinite() || value.isZero() || truncated.equals(MIN_VALUE)) {
            return truncated;
        }
        return IntWords.hasFractionalPart(value) ? truncated.subtract(ONE) : truncated;
    }

    /** 从任意 Integral 实现转换，扩宽时符号扩展，缩窄时保留低 128 位。 */
    public static Int128 of(Integral<?> value) {
        Objects.requireNonNull(value);
        if (value instanceof Int128 same) {
            return same;
        }
        int groups = value.format().bitWidth() / 64;
        long sign = value.isNegative() ? -1L : 0L;
        long high = groups >= 2 ? value.getLong(groups - 2) : sign;
        return new Int128(high, value.getLong(groups - 1));
    }

    /**
     * 从任意 Binary 实现的精确源数值向零截断，越界时钳制到当前位宽的对应极值。
     * NaN 和正负零转为零，正负无穷分别转为最大值和最小值。
     */
    public static Int128 of(Binary<?> value) {
        Objects.requireNonNull(value);
        if (value.isNaN() || value.isZero()) {
            return ZERO;
        }
        boolean negative = value.signBit();
        if (value.isInfinite()) {
            return negative ? MIN_VALUE : MAX_VALUE;
        }
        if (!value.isNormal()) {
            return ZERO;
        }

        int precision = value.format().precision();
        long scale = value.scaleExponent();
        long exponent = scale + precision - 1L;
        if (exponent < 0) {
            return ZERO;
        }
        if (exponent >= 127) {
            return negative ? MIN_VALUE : MAX_VALUE;
        }

        int groups = (int) ((precision + 63L) / 64);
        long[] magnitude = new long[2];
        for (int group = 0; group < groups; group++) {
            long wordScale = scale + (groups - 1L - group) * 64;
            if (wordScale <= -64) {
                break;
            }
            long word = value.getSignificandLong(group);
            if (wordScale < 0) {
                magnitude[0] |= word >>> (int) -wordScale;
            } else {
                int index = (int) (wordScale / 64);
                int bits = (int) (wordScale & 63);
                if (index < magnitude.length) {
                    magnitude[index] |= word << bits;
                    if (bits != 0 && index + 1 < magnitude.length) {
                        magnitude[index + 1] |= word >>> (64 - bits);
                    }
                }
            }
        }
        if (negative) {
            IntWords.negateInPlace(magnitude);
        }
        return fromLowWords(magnitude);
    }

    @Override
    public Format format() {
        return FORMAT;
    }

    @Override
    public int toInt() {
        return (int) l1;
    }

    @Override
    public long toLong() {
        return l1;
    }

    private long[] magnitude() {
        long[] words = {l1, l0};
        if (isNegative()) {
            IntWords.negateInPlace(words);
        }
        return words;
    }

    @Override
    public float toFloat() {
        return Float.intBitsToFloat((int) IntWords.primitiveBits(magnitude(), isNegative(), 24, 127, 8));
    }

    @Override
    public double toDouble() {
        return Double.longBitsToDouble(IntWords.primitiveBits(magnitude(), isNegative(), 53, 1023, 11));
    }

    @Override
    public String toString() {
        return isZero() ? "0" : IntText.toDecimal(magnitude(), isNegative());
    }

    /** 按十进制数值解析为 128-bit 整数，超出范围时回绕。 */
    public static Int128 parseInt(String value) {
        return fromLowWords(IntText.parseDecimal(value, 2));
    }

    /** 仅校验 parseInt(String) 接受的十进制语法。 */
    public static boolean isValid(String value) {
        return IntText.isValid(value);
    }

    @Override
    public String toHexString() {
        return "0x%016x%016x".formatted(l0, l1);
    }

    /** 将小写十六进制原始位模式解析为 128-bit 整数。 */
    public static Int128 parseHexInt(String value) {
        return fromLowWords(IntText.parseHex(value, 2));
    }

    /** 仅校验 parseHexInt(String) 接受的小写十六进制语法。 */
    public static boolean isHexValid(String value) {
        return IntText.isHexValid(value);
    }

    private static Int128 fromLowWords(long[] words) {
        return new Int128(words[1], words[0]);
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof Int128 other && l0 == other.l0 && l1 == other.l1;
    }

    @Override
    public int hashCode() {
        return 31 * Long.hashCode(l0) + Long.hashCode(l1);
    }

    @Override
    public Int128 and(Int128 other) {
        Objects.requireNonNull(other);
        return new Int128(l0 & other.l0, l1 & other.l1);
    }

    @Override
    public Int128 or(Int128 other) {
        Objects.requireNonNull(other);
        return new Int128(l0 | other.l0, l1 | other.l1);
    }

    @Override
    public Int128 not() {
        return new Int128(~l0, ~l1);
    }

    @Override
    public Int128 xor(Int128 other) {
        Objects.requireNonNull(other);
        return new Int128(l0 ^ other.l0, l1 ^ other.l1);
    }

    @Override
    public Int128 shift(int bits) {
        int distance = (int) (Math.abs((long) bits) % 128);
        if (distance == 0) {
            return this;
        }
        if (bits > 0) {
            if (distance >= 64) {
                int shift = distance - 64;
                return new Int128(shift == 0 ? l1 : l1 << shift, 0);
            }
            return new Int128((l0 << distance) | (l1 >>> (64 - distance)), l1 << distance);
        }

        if (distance >= 64) {
            int shift = distance - 64;
            long low = shift == 0 ? l0 : l0 >> shift;
            return new Int128(l0 < 0 ? -1L : 0L, low);
        }
        return new Int128(l0 >> distance,
                (l1 >>> distance) | (l0 << (64 - distance)));
    }

    @Override
    public Int128 add(Int128 other) {
        Objects.requireNonNull(other);
        long low = l1 + other.l1;
        long carry = Long.compareUnsigned(low, l1) < 0 ? 1L : 0L;
        return new Int128(l0 + other.l0 + carry, low);
    }

    @Override
    public Int128 subtract(Int128 other) {
        Objects.requireNonNull(other);
        long low = l1 - other.l1;
        long borrow = Long.compareUnsigned(l1, other.l1) < 0 ? 1L : 0L;
        return new Int128(l0 - other.l0 - borrow, low);
    }

    @Override
    public Int128 negate() {
        long low = -l1;
        return new Int128(~l0 + (l1 == 0 ? 1L : 0L), low);
    }

    @Override
    public Int128 successor() {
        return add(ONE);
    }

    @Override
    public Int128 multiply(Int128 other) {
        Objects.requireNonNull(other);
        long low = l1 * other.l1;
        long high = Math.unsignedMultiplyHigh(l1, other.l1)
                + l0 * other.l1
                + l1 * other.l0;
        return new Int128(high, low);
    }

    @Override
    public Int128 mod(Int128 modulus) {
        IntModular.requirePositiveModulus(modulus);
        if (modulus.equals(ONE) || isZero()) {
            return ZERO;
        }
        if (!isNegative() && compareTo(modulus) < 0) {
            return this;
        }
        if (modulus.bitCount() == 1) {
            return and(modulus.subtract(ONE));
        }
        return fromResidue(IntModular.mod(this, modulus));
    }

    @Override
    public Int128 multiplyMod(Int128 other, Int128 modulus) {
        Objects.requireNonNull(other, "other");
        IntModular.requirePositiveModulus(modulus);
        if (modulus.equals(ONE) || isZero() || other.isZero()) {
            return ZERO;
        }
        if (modulus.bitCount() == 1) {
            // 二次幂模数整除 2^W，乘积回绕不改变余数。
            return multiply(other).and(modulus.subtract(ONE));
        }
        return fromResidue(IntModular.multiplyMod(this, other, modulus));
    }

    private static Int128 fromResidue(long[] words) {
        return words.length == 0 ? ZERO : of(words.length == 1 ? 0 : words[1], words[0]);
    }

    @Override
    public int compareTo(Int128 other) {
        Objects.requireNonNull(other);
        int comparison = Long.compare(l0, other.l0);
        return comparison != 0 ? comparison : Long.compareUnsigned(l1, other.l1);
    }

    @Override
    public int signum() {
        return isNegative() ? -1 : isZero() ? 0 : 1;
    }

    @Override
    public boolean isZero() {
        return (l0 | l1) == 0;
    }

    @Override
    public boolean isNegative() {
        return l0 < 0;
    }

    @Override
    public long getLong(int index) {
        return switch (index) {
            case 0 -> l0;
            case 1 -> l1;
            default -> throw new IndexOutOfBoundsException(index);
        };
    }

    @Override
    public boolean testBit(int index) {
        if (index < 0 || index >= 128) {
            throw new IndexOutOfBoundsException(index);
        }
        long word = index < 64 ? l1 : l0;
        return (word & (1L << (index & 63))) != 0;
    }

    @Override
    public int bitLength() {
        long mask = l0 >> 63;
        long high = l0 ^ mask;
        if (high != 0) {
            return 128 - Long.numberOfLeadingZeros(high);
        }
        long low = l1 ^ mask;
        return low == 0 ? 0 : 64 - Long.numberOfLeadingZeros(low);
    }

    @Override
    public int bitCount() {
        return Long.bitCount(l0) + Long.bitCount(l1);
    }
}
