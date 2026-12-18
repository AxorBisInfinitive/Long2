package love.crysh.long2.binaries.binary1280;

import java.util.Objects;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.BinaryMath;
import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.util.interfaces.MutableBinary;
import love.crysh.long2.binaries.internal.BinaryComparison;

import static love.crysh.long2.binaries.binary1280.Binary1280Encoding.*;

/**
 * Mutable 1280-bit binary floating-point value with a 160-byte big-endian encoding.
 * In-place operations retain this instance and its twenty value words.
 */
public final class MutableBinary1280 implements MutableBinary<MutableBinary1280>, BinaryMath {
    private static final long NAN_TOP = 0x7fff_fffc_0000_0000L;
    private static final int RAW_BYTES = WORDS * Long.BYTES;

    public static final Format FORMAT = Binary1280.FORMAT;

    private long l0;
    private long l1;
    private long l2;
    private long l3;
    private long l4;
    private long l5;
    private long l6;
    private long l7;
    private long l8;
    private long l9;
    private long l10;
    private long l11;
    private long l12;
    private long l13;
    private long l14;
    private long l15;
    private long l16;
    private long l17;
    private long l18;
    private long l19;

    private long[] workspace;
    private int[] divisionWorkspace;
    private boolean readingExternal;

    private MutableBinary1280() {
    }

    static MutableBinary1280 empty() {
        return new MutableBinary1280();
    }

    private MutableBinary1280(long l0, long l1, long l2, long l3, long l4,
            long l5, long l6, long l7, long l8, long l9,
            long l10, long l11, long l12, long l13, long l14,
            long l15, long l16, long l17, long l18, long l19) {
        writeRaw(l0, l1, l2, l3, l4, l5, l6, l7, l8, l9,
                l10, l11, l12, l13, l14, l15, l16, l17, l18, l19);
    }

    private void writeRaw(long w0, long w1, long w2, long w3, long w4,
            long w5, long w6, long w7, long w8, long w9,
            long w10, long w11, long w12, long w13, long w14,
            long w15, long w16, long w17, long w18, long w19) {
        l0 = w0;
        l1 = w1;
        l2 = w2;
        l3 = w3;
        l4 = w4;
        l5 = w5;
        l6 = w6;
        l7 = w7;
        l8 = w8;
        l9 = w9;
        l10 = w10;
        l11 = w11;
        l12 = w12;
        l13 = w13;
        l14 = w14;
        l15 = w15;
        l16 = w16;
        l17 = w17;
        l18 = w18;
        l19 = w19;
    }

    void writeWords(long[] out, int offset) {
        l0 = out[offset + 19];
        l1 = out[offset + 18];
        l2 = out[offset + 17];
        l3 = out[offset + 16];
        l4 = out[offset + 15];
        l5 = out[offset + 14];
        l6 = out[offset + 13];
        l7 = out[offset + 12];
        l8 = out[offset + 11];
        l9 = out[offset + 10];
        l10 = out[offset + 9];
        l11 = out[offset + 8];
        l12 = out[offset + 7];
        l13 = out[offset + 6];
        l14 = out[offset + 5];
        l15 = out[offset + 4];
        l16 = out[offset + 3];
        l17 = out[offset + 2];
        l18 = out[offset + 1];
        l19 = out[offset];
    }

    void copyLowerWords(long[] out, int offset) {
        out[offset] = l19;
        out[offset + 1] = l18;
        out[offset + 2] = l17;
        out[offset + 3] = l16;
        out[offset + 4] = l15;
        out[offset + 5] = l14;
        out[offset + 6] = l13;
        out[offset + 7] = l12;
        out[offset + 8] = l11;
        out[offset + 9] = l10;
        out[offset + 10] = l9;
        out[offset + 11] = l8;
        out[offset + 12] = l7;
        out[offset + 13] = l6;
        out[offset + 14] = l5;
        out[offset + 15] = l4;
        out[offset + 16] = l3;
        out[offset + 17] = l2;
        out[offset + 18] = l1;
    }

    private void checkMutationAllowed() {
        if (readingExternal) {
            throw new IllegalStateException("Reentrant mutation while reading an external value");
        }
    }

    long[] workspace(int capacity) {
        return workspace(capacity, 0, 0);
    }

    /** Grows scratch between stages, preserving only the range still needed. */
    long[] workspace(int capacity, int liveOffset, int liveWords) {
        if (workspace == null || workspace.length < capacity) {
            long[] grown = new long[capacity];
            if (liveWords != 0) {
                System.arraycopy(workspace, liveOffset, grown, liveOffset, liveWords);
            }
            workspace = grown;
        }
        return workspace;
    }

    int[] divisionWorkspace(int capacity) {
        if (capacity == 0) {
            return null;
        }
        if (divisionWorkspace == null || divisionWorkspace.length < capacity) {
            divisionWorkspace = new int[capacity];
        }
        return divisionWorkspace;
    }

    MutableBinary1280 finishTemporary() {
        workspace = null;
        divisionWorkspace = null;
        return this;
    }

    long getRawLong(int index) {
        return switch (index) {
            case 0 -> l0;
            case 1 -> l1;
            case 2 -> l2;
            case 3 -> l3;
            case 4 -> l4;
            case 5 -> l5;
            case 6 -> l6;
            case 7 -> l7;
            case 8 -> l8;
            case 9 -> l9;
            case 10 -> l10;
            case 11 -> l11;
            case 12 -> l12;
            case 13 -> l13;
            case 14 -> l14;
            case 15 -> l15;
            case 16 -> l16;
            case 17 -> l17;
            case 18 -> l18;
            case 19 -> l19;
            default -> throw new IndexOutOfBoundsException(index);
        };
    }

    MutableBinary1280 setRawWords(long w0, long w1, long w2, long w3, long w4,
            long w5, long w6, long w7, long w8, long w9,
            long w10, long w11, long w12, long w13, long w14,
            long w15, long w16, long w17, long w18, long w19) {
        writeRaw(w0, w1, w2, w3, w4, w5, w6, w7, w8, w9,
                w10, w11, w12, w13, w14, w15, w16, w17, w18, w19);
        return this;
    }

    MutableBinary1280 setSpecial(boolean negative, int exponent, boolean nan) {
        long top = (negative ? Long.MIN_VALUE : 0)
                | ((long) exponent << TOP_FRACTION_BITS)
                | (nan ? NAN_TOP & FRACTION_MASK : 0);
        return setRawWords(top, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    void copyWordsFrom(MutableBinary1280 value) {
        writeRaw(value.l0, value.l1, value.l2, value.l3, value.l4, value.l5, value.l6, value.l7,
                value.l8, value.l9, value.l10, value.l11, value.l12, value.l13, value.l14, value.l15,
                value.l16, value.l17, value.l18, value.l19);
    }

    void setRawWord(int index, long word) {
        switch (index) {
            case 0 -> l0 = word;
            case 1 -> l1 = word;
            case 2 -> l2 = word;
            case 3 -> l3 = word;
            case 4 -> l4 = word;
            case 5 -> l5 = word;
            case 6 -> l6 = word;
            case 7 -> l7 = word;
            case 8 -> l8 = word;
            case 9 -> l9 = word;
            case 10 -> l10 = word;
            case 11 -> l11 = word;
            case 12 -> l12 = word;
            case 13 -> l13 = word;
            case 14 -> l14 = word;
            case 15 -> l15 = word;
            case 16 -> l16 = word;
            case 17 -> l17 = word;
            case 18 -> l18 = word;
            case 19 -> l19 = word;
            default -> throw new IndexOutOfBoundsException(index);
        }
    }

    long encodedExponent() {
        return (l0 >>> TOP_FRACTION_BITS) & EXPONENT_MASK;
    }

    long magnitudeWord(int index) {
        if (index == WORDS - 1) {
            return (l0 & FRACTION_MASK) | (encodedExponent() == 0 ? 0 : HIDDEN_BIT);
        }
        return getRawLong(WORDS - 1 - index);
    }

    boolean emptyFraction() {
        return ((l0 & FRACTION_MASK) | l1 | l2 | l3 | l4 | l5 | l6 | l7 | l8 | l9
                | l10 | l11 | l12 | l13 | l14 | l15 | l16 | l17 | l18 | l19) == 0;
    }

    boolean sameMiddleWords(MutableBinary1280 other) {
        return ((l1 ^ other.l1) | (l2 ^ other.l2) | (l3 ^ other.l3) | (l4 ^ other.l4)
                | (l5 ^ other.l5) | (l6 ^ other.l6) | (l7 ^ other.l7) | (l8 ^ other.l8)
                | (l9 ^ other.l9) | (l10 ^ other.l10) | (l11 ^ other.l11) | (l12 ^ other.l12)
                | (l13 ^ other.l13) | (l14 ^ other.l14) | (l15 ^ other.l15) | (l16 ^ other.l16)
                | (l17 ^ other.l17) | (l18 ^ other.l18)) == 0;
    }

    long compactNormalSignificand() {
        int shift = PRECISION % Long.SIZE;
        long lowMask = (1L << shift) - 1;
        if (l19 != 0 || ((l1 & lowMask) | middleTail()) != 0 || encodedExponent() == 0) {
            return 0;
        }
        return (((l0 & FRACTION_MASK) | HIDDEN_BIT) << (Long.SIZE - shift)) | (l1 >>> shift);
    }

    long compact65NormalLow() {
        int shift = (PRECISION - Long.SIZE - 1) % Long.SIZE;
        long bit = 1L << shift;
        if (l19 != 0 || (l1 & ((bit << 1) - 1)) != bit || middleTail() != 0 || encodedExponent() == 0) {
            return 0;
        }
        return ((l0 & FRACTION_MASK) << (Long.SIZE - shift)) | (l1 >>> shift);
    }

    private long middleTail() {
        return l2 | l3 | l4 | l5 | l6 | l7 | l8 | l9 | l10 | l11 | l12 | l13 | l14 | l15 | l16 | l17 | l18;
    }

    public static MutableBinary1280 of(long value) {
        return new MutableBinary1280().set(value).finishTemporary();
    }

    public static MutableBinary1280 of(float value) {
        return new MutableBinary1280().set(value).finishTemporary();
    }

    public static MutableBinary1280 of(double value) {
        return new MutableBinary1280().set(value).finishTemporary();
    }

    public static MutableBinary1280 of(String value) {
        return new MutableBinary1280().setText(value);
    }

    public static MutableBinary1280 of(byte[] bytes) {
        return new MutableBinary1280().setRawBytes(bytes);
    }

    public static MutableBinary1280 of(Integral<?> value) {
        return new MutableBinary1280().set(value).finishTemporary();
    }

    public static MutableBinary1280 of(Binary<?> value) {
        return new MutableBinary1280().set(value).finishTemporary();
    }

    public static boolean isValid(String value) {
        return Binary1280.isValid(value);
    }

    @Override
    public MutableBinary1280 copy() {
        return new MutableBinary1280(l0, l1, l2, l3, l4, l5, l6, l7, l8, l9,
                l10, l11, l12, l13, l14, l15, l16, l17, l18, l19);
    }

    @Override
    public Binary1280 toImmutable() {
        return immutableWithTop(l0);
    }

    Binary1280 immutableWithTop(long top) {
        return Binary1280.fromRawBits(top, l1, l2, l3, l4, l5, l6, l7, l8, l9,
                l10, l11, l12, l13, l14, l15, l16, l17, l18, l19);
    }

    @Override
    public MutableBinary1280 set(Binary<?> value) {
        checkMutationAllowed();
        Objects.requireNonNull(value);
        if (value instanceof MutableBinary1280 mutable) {
            return setSameBitsAsValue(mutable);
        }
        if (value instanceof Binary1280 immutable) {
            if (immutable.isNaN()) {
                return setCanonicalNaN();
            }
            return setRawValue(immutable);
        }
        readingExternal = true;
        try {
            return MutableBinary1280Math.setFromBinary(this, value);
        } finally {
            readingExternal = false;
        }
    }

    @Override
    public MutableBinary1280 set(Integral<?> value) {
        checkMutationAllowed();
        Objects.requireNonNull(value);
        readingExternal = true;
        try {
            return MutableBinary1280Math.setFromInt(this, value);
        } finally {
            readingExternal = false;
        }
    }

    @Override
    public MutableBinary1280 set(long value) {
        checkMutationAllowed();
        return MutableBinary1280Math.setLong(this, value);
    }

    @Override
    public MutableBinary1280 set(float value) {
        checkMutationAllowed();
        return MutableBinary1280Math.setFloat(this, value);
    }

    @Override
    public MutableBinary1280 set(double value) {
        checkMutationAllowed();
        return MutableBinary1280Math.setDouble(this, value);
    }

    @Override
    public MutableBinary1280 setText(String value) {
        checkMutationAllowed();
        writeWords(Binary1280Decimal.parseWords(value), 0);
        return this;
    }

    @Override
    public MutableBinary1280 setRawBytes(byte[] bytes) {
        checkMutationAllowed();
        Objects.requireNonNull(bytes);
        if (bytes.length != RAW_BYTES) {
            throw new IllegalArgumentException("bytes must contain exactly 160 elements");
        }
        writeRaw(readLong(bytes, 0), readLong(bytes, 8), readLong(bytes, 16), readLong(bytes, 24),
                readLong(bytes, 32), readLong(bytes, 40), readLong(bytes, 48), readLong(bytes, 56),
                readLong(bytes, 64), readLong(bytes, 72), readLong(bytes, 80), readLong(bytes, 88),
                readLong(bytes, 96), readLong(bytes, 104), readLong(bytes, 112), readLong(bytes, 120),
                readLong(bytes, 128), readLong(bytes, 136), readLong(bytes, 144), readLong(bytes, 152));
        return this;
    }

    private static long readLong(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xffL) << 56)
                | ((bytes[offset + 1] & 0xffL) << 48)
                | ((bytes[offset + 2] & 0xffL) << 40)
                | ((bytes[offset + 3] & 0xffL) << 32)
                | ((bytes[offset + 4] & 0xffL) << 24)
                | ((bytes[offset + 5] & 0xffL) << 16)
                | ((bytes[offset + 6] & 0xffL) << 8)
                | (bytes[offset + 7] & 0xffL);
    }

    private MutableBinary1280 setRawValue(Binary1280 value) {
        return writeFrom(value, value.getRawLong(0));
    }

    MutableBinary1280 writeFrom(Binary1280 value, long top) {
        writeRaw(top, value.getRawLong(1), value.getRawLong(2), value.getRawLong(3),
                value.getRawLong(4), value.getRawLong(5), value.getRawLong(6), value.getRawLong(7),
                value.getRawLong(8), value.getRawLong(9), value.getRawLong(10), value.getRawLong(11),
                value.getRawLong(12), value.getRawLong(13), value.getRawLong(14), value.getRawLong(15),
                value.getRawLong(16), value.getRawLong(17), value.getRawLong(18), value.getRawLong(19));
        return this;
    }

    private MutableBinary1280 setSameBitsAsValue(MutableBinary1280 value) {
        if (value.isNaN()) {
            return setCanonicalNaN();
        }
        if (value != this) {
            copyWordsFrom(value);
        }
        return this;
    }

    MutableBinary1280 setCanonicalNaN() {
        writeRaw(NAN_TOP, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        return this;
    }

    @Override
    public MutableBinary1280 add(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.add(this, other, false);
    }

    @Override
    public <U extends Object & Binary<?>> MutableBinary1280 add(U other) {
        if (other instanceof MutableBinary1280 same) {
            return add(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.add(this, mixed, false);
        }
        return add(compatibleOperand(other));
    }

    @Override
    public MutableBinary1280 subtract(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.add(this, other, true);
    }

    @Override
    public <U extends Object & Binary<?>> MutableBinary1280 subtract(U other) {
        if (other instanceof MutableBinary1280 same) {
            return subtract(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.add(this, mixed, true);
        }
        return subtract(compatibleOperand(other));
    }

    @Override
    public MutableBinary1280 multiply(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.multiply(this, other);
    }

    @Override
    public <U extends Object & Binary<?>> MutableBinary1280 multiply(U other) {
        if (other instanceof MutableBinary1280 same) {
            return multiply(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.multiply(this, mixed);
        }
        return multiply(compatibleOperand(other));
    }

    @Override
    public MutableBinary1280 divide(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.divide(this, other);
    }

    @Override
    public <U extends Object & Binary<?>> MutableBinary1280 divide(U other) {
        if (other instanceof MutableBinary1280 same) {
            return divide(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.divide(this, mixed);
        }
        return divide(compatibleOperand(other));
    }

    @Override
    public MutableBinary1280 remainder(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.remainder(this, other, false);
    }

    @Override
    public <U extends Object & Binary<?>> MutableBinary1280 remainder(U other) {
        if (other instanceof MutableBinary1280 same) {
            return remainder(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.remainderMixed(this, mixed, false);
        }
        return remainder(compatibleOperand(other));
    }

    private static void requireCompatibleFormat(Binary<?> value) {
        Objects.requireNonNull(value);
        if (!FORMAT.equals(value.format())) {
            throw new IllegalArgumentException("Binary formats must match");
        }
    }

    private static MutableBinary1280 compatibleOperand(Binary<?> value) {
        requireCompatibleFormat(value);
        return value instanceof MutableBinary1280 mutable ? mutable : MutableBinary1280.of(value);
    }

    private MutableBinary1280 externalAssignOperand(Binary<?> value) {
        readingExternal = true;
        try {
            requireCompatibleFormat(value);
            return compatibleOperand(value);
        } finally {
            readingExternal = false;
        }
    }

    @Override
    public MutableBinary1280 negate() {
        return MutableBinary1280Arithmetic.sign(this, false);
    }

    @Override
    public MutableBinary1280 ulp() {
        return MutableBinary1280Arithmetic.ulp(this);
    }

    @Override
    public MutableBinary1280 nextUp() {
        return MutableBinary1280Arithmetic.step(this, true);
    }

    @Override
    public MutableBinary1280 nextDown() {
        return MutableBinary1280Arithmetic.step(this, false);
    }

    @Override
    public MutableBinary1280 addAssign(MutableBinary1280 other) {
        checkMutationAllowed();
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.addAssign(this, other, false);
    }

    @Override
    public MutableBinary1280 addAssign(Binary<?> other) {
        checkMutationAllowed();
        if (other instanceof MutableBinary1280 same) {
            return addAssign(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.addAssign(this, mixed, false);
        }
        return addAssign(externalAssignOperand(other));
    }

    @Override
    public MutableBinary1280 subtractAssign(MutableBinary1280 other) {
        checkMutationAllowed();
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.addAssign(this, other, true);
    }

    @Override
    public MutableBinary1280 subtractAssign(Binary<?> other) {
        checkMutationAllowed();
        if (other instanceof MutableBinary1280 same) {
            return subtractAssign(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.addAssign(this, mixed, true);
        }
        return subtractAssign(externalAssignOperand(other));
    }

    @Override
    public MutableBinary1280 multiplyAssign(MutableBinary1280 other) {
        checkMutationAllowed();
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.multiplyAssign(this, other);
    }

    @Override
    public MutableBinary1280 multiplyAssign(Binary<?> other) {
        checkMutationAllowed();
        if (other instanceof MutableBinary1280 same) {
            return multiplyAssign(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.multiplyAssign(this, mixed);
        }
        return multiplyAssign(externalAssignOperand(other));
    }

    @Override
    public MutableBinary1280 divideAssign(MutableBinary1280 other) {
        checkMutationAllowed();
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.divideAssign(this, other);
    }

    @Override
    public MutableBinary1280 divideAssign(Binary<?> other) {
        checkMutationAllowed();
        if (other instanceof MutableBinary1280 same) {
            return divideAssign(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.divideAssign(this, mixed);
        }
        return divideAssign(externalAssignOperand(other));
    }

    @Override
    public MutableBinary1280 remainderAssign(MutableBinary1280 other) {
        checkMutationAllowed();
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.remainderAssign(this, other, false);
    }

    @Override
    public MutableBinary1280 remainderAssign(Binary<?> other) {
        checkMutationAllowed();
        if (other instanceof MutableBinary1280 same) {
            return remainderAssign(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.remainderAssign(this, mixed, false);
        }
        return remainderAssign(externalAssignOperand(other));
    }

    @Override
    public MutableBinary1280 ieeeRemainderAssign(MutableBinary1280 other) {
        checkMutationAllowed();
        Objects.requireNonNull(other);
        return MutableBinary1280Arithmetic.remainderAssign(this, other, true);
    }

    @Override
    public MutableBinary1280 ieeeRemainderAssign(Binary<?> other) {
        checkMutationAllowed();
        if (other instanceof MutableBinary1280 same) {
            return ieeeRemainderAssign(same);
        }
        if (other instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.remainderAssign(this, mixed, true);
        }
        return ieeeRemainderAssign(externalAssignOperand(other));
    }

    @Override
    public MutableBinary1280 fmaAssign(MutableBinary1280 multiplier, MutableBinary1280 addend) {
        checkMutationAllowed();
        Objects.requireNonNull(multiplier);
        Objects.requireNonNull(addend);
        return MutableBinary1280Arithmetic.fmaAssign(this, multiplier, addend);
    }

    @Override
    public MutableBinary1280 fmaAssign(Binary<?> multiplier, Binary<?> addend) {
        checkMutationAllowed();
        Objects.requireNonNull(multiplier);
        Objects.requireNonNull(addend);
        if (multiplier instanceof MutableBinary1280 b && addend instanceof MutableBinary1280 c) {
            return fmaAssign(b, c);
        }
        if (isNative(multiplier) && isNative(addend)) {
            return MutableBinary1280Arithmetic.fmaAssignMixed(this, multiplier, addend);
        }
        MutableBinary1280 b, c;
        readingExternal = true;
        try {
            requireCompatibleFormat(multiplier);
            requireCompatibleFormat(addend);
            b = compatibleOperand(multiplier);
            c = compatibleOperand(addend);
        } finally {
            readingExternal = false;
        }
        return fmaAssign(b, c);
    }

    @Override
    public MutableBinary1280 negateAssign() {
        checkMutationAllowed();
        return MutableBinary1280Arithmetic.signAssign(this, false);
    }

    @Override
    public MutableBinary1280 absAssign() {
        checkMutationAllowed();
        return MutableBinary1280Arithmetic.signAssign(this, true);
    }

    @Override
    public MutableBinary1280 sqrtAssign() {
        checkMutationAllowed();
        return MutableBinary1280Arithmetic.sqrtAssign(this);
    }

    @Override
    public MutableBinary1280 scalbAssign(long scaleFactor) {
        checkMutationAllowed();
        return MutableBinary1280Arithmetic.scalbAssign(this, scaleFactor);
    }

    @Override
    public MutableBinary1280 nextUpAssign() {
        checkMutationAllowed();
        return MutableBinary1280Arithmetic.stepAssign(this, true);
    }

    @Override
    public MutableBinary1280 nextDownAssign() {
        checkMutationAllowed();
        return MutableBinary1280Arithmetic.stepAssign(this, false);
    }

    public static MutableBinary1280 fma(
            MutableBinary1280 multiplicand, MutableBinary1280 multiplier, MutableBinary1280 addend) {
        Objects.requireNonNull(multiplicand);
        Objects.requireNonNull(multiplier);
        Objects.requireNonNull(addend);
        return MutableBinary1280Arithmetic.fma(multiplicand, multiplier, addend);
    }

    public static MutableBinary1280 fma(
            Binary<?> multiplicand, Binary<?> multiplier, Binary<?> addend) {
        Objects.requireNonNull(multiplicand);
        Objects.requireNonNull(multiplier);
        Objects.requireNonNull(addend);
        if (multiplicand instanceof MutableBinary1280 a && multiplier instanceof MutableBinary1280 b
                && addend instanceof MutableBinary1280 c) {
            return fma(a, b, c);
        }
        if (isNative(multiplicand) && isNative(multiplier) && isNative(addend)) {
            return MutableBinary1280Arithmetic.fmaMixed(multiplicand, multiplier, addend);
        }
        requireCompatibleFormat(multiplicand);
        requireCompatibleFormat(multiplier);
        requireCompatibleFormat(addend);
        return MutableBinary1280Arithmetic.fma(
                compatibleOperand(multiplicand),
                compatibleOperand(multiplier),
                compatibleOperand(addend));
    }

    public static MutableBinary1280 ieeeRemainder(MutableBinary1280 dividend, MutableBinary1280 divisor) {
        Objects.requireNonNull(dividend);
        Objects.requireNonNull(divisor);
        return MutableBinary1280Arithmetic.remainder(dividend, divisor, true);
    }

    public static MutableBinary1280 ieeeRemainder(Binary<?> dividend, Binary<?> divisor) {
        Objects.requireNonNull(dividend);
        Objects.requireNonNull(divisor);
        if (dividend instanceof MutableBinary1280 a && divisor instanceof MutableBinary1280 b) {
            return ieeeRemainder(a, b);
        }
        if (isNative(dividend) && isNative(divisor)) {
            return MutableBinary1280Arithmetic.remainderMixed(dividend, divisor, true);
        }
        requireCompatibleFormat(dividend);
        requireCompatibleFormat(divisor);
        return MutableBinary1280Arithmetic.remainder(
                compatibleOperand(dividend), compatibleOperand(divisor), true);
    }

    public static MutableBinary1280 sqrt(MutableBinary1280 value) {
        Objects.requireNonNull(value);
        return MutableBinary1280Arithmetic.sqrt(value);
    }

    public static MutableBinary1280 sqrt(Binary<?> value) {
        if (value instanceof MutableBinary1280 same) {
            return sqrt(same);
        }
        if (value instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.sqrt(mixed);
        }
        return MutableBinary1280Arithmetic.sqrt(compatibleOperand(value));
    }

    public static MutableBinary1280 scalb(MutableBinary1280 value, long scaleFactor) {
        return MutableBinary1280Arithmetic.scalb(Objects.requireNonNull(value), scaleFactor);
    }

    public static MutableBinary1280 scalb(Binary<?> value, long scaleFactor) {
        if (value instanceof MutableBinary1280 same) {
            return scalb(same, scaleFactor);
        }
        if (value instanceof Binary1280 mixed) {
            return MutableBinary1280Arithmetic.scalb(mixed, scaleFactor);
        }
        return MutableBinary1280Arithmetic.scalb(compatibleOperand(value), scaleFactor);
    }

    public static MutableBinary1280 abs(MutableBinary1280 value) {
        return MutableBinary1280Arithmetic.sign(Objects.requireNonNull(value), true);
    }

    public static MutableBinary1280 abs(Binary<?> value) {
        if (value instanceof MutableBinary1280 same) {
            return abs(same);
        }
        if (value instanceof Binary1280 mixed) {
            MutableBinary1280 result = empty();
            return mixed.isNaN() ? result.setCanonicalNaN() : result.writeFrom(mixed, mixed.getRawLong(0) & Long.MAX_VALUE);
        }
        return MutableBinary1280Arithmetic.sign(compatibleOperand(value), true);
    }

    @Override
    public Format format() {
        return FORMAT;
    }

    @Override
    public byte[] toBytes() {
        byte[] bytes = new byte[RAW_BYTES];
        for (int group = 0; group < WORDS; group++) {
            long word = getRawLong(group);
            for (int i = 0; i < Long.BYTES; i++) {
                bytes[group * Long.BYTES + i] = (byte) (word >>> (56 - i * 8));
            }
        }
        return bytes;
    }

    @Override
    public boolean signBit() {
        return l0 < 0;
    }

    @Override
    public boolean isNaN() {
        return encodedExponent() == EXPONENT_MASK && !emptyFraction();
    }

    @Override
    public boolean isInfinite() {
        return encodedExponent() == EXPONENT_MASK && emptyFraction();
    }

    @Override
    public boolean isFinite() {
        return encodedExponent() != EXPONENT_MASK;
    }

    @Override
    public boolean isZero() {
        return encodedExponent() == 0 && emptyFraction();
    }

    @Override
    public boolean isNormal() {
        return encodedExponent() != 0 && isFinite();
    }

    @Override
    public boolean isSubnormal() {
        return encodedExponent() == 0 && !emptyFraction();
    }

    @Override
    public long scaleExponent() {
        if (!isFinite()) {
            throw new IllegalStateException("A finite value is required");
        }
        long encoded = encodedExponent();
        return encoded == 0 ? QMIN : encoded - BIAS - FRACTION_BITS;
    }

    @Override
    public long getSignificandLong(int index) {
        if (!isFinite()) {
            throw new IllegalStateException("A finite value is required");
        }
        if (index < 0 || index >= WORDS) {
            throw new IndexOutOfBoundsException(index);
        }
        return index == 0 ? (l0 & FRACTION_MASK) | (encodedExponent() == 0 ? 0 : HIDDEN_BIT)
                : getRawLong(index);
    }

    @Override
    public Comparison compareNumerically(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        if (isNaN() || other.isNaN()) {
            return Comparison.UNORDERED;
        }
        int comparison = compareOrdered(other);
        return comparison < 0 ? Comparison.LESS : comparison > 0 ? Comparison.GREATER : Comparison.EQUAL;
    }

    @Override
    public <U extends Object & Binary<?>> Comparison compareNumerically(U other) {
        Objects.requireNonNull(other);
        return other instanceof MutableBinary1280 same
                ? compareNumerically(same)
                : BinaryComparison.compare(this, other);
    }

    @Override
    public int compareTo(MutableBinary1280 other) {
        Objects.requireNonNull(other);
        if (isNaN() || other.isNaN()) {
            return Boolean.compare(isNaN(), other.isNaN());
        }
        if (isZero() && other.isZero()) {
            return Boolean.compare(other.signBit(), signBit());
        }
        return compareOrdered(other);
    }

    private int compareOrdered(MutableBinary1280 other) {
        if (isZero() && other.isZero()) {
            return 0;
        }
        if (signBit() != other.signBit()) {
            return signBit() ? -1 : 1;
        }
        for (int i = 0; i < WORDS; i++) {
            int comparison = Long.compareUnsigned(getRawLong(i), other.getRawLong(i));
            if (comparison != 0) {
                return signBit() ? -comparison : comparison;
            }
        }
        return 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof MutableBinary1280 other)) {
            return false;
        }
        return isNaN() && other.isNaN()
                || compareOrdered(other) == 0 && signBit() == other.signBit();
    }

    @Override
    public int hashCode() {
        if (isNaN()) {
            return Long.hashCode(NAN_TOP);
        }
        int hash = Long.hashCode(l0);
        for (int i = 1; i < WORDS; i++) {
            hash = 31 * hash + Long.hashCode(getRawLong(i));
        }
        return hash;
    }

    @Override
    public float toFloat() {
        return Float.intBitsToFloat((int) primitiveBits(24, -126, 127, 8));
    }

    @Override
    public double toDouble() {
        return Double.longBitsToDouble(primitiveBits(53, -1022, 1023, 11));
    }

    private long primitiveBits(int precision, int emin, int emax, int exponentBits) {
        int fractionBits = precision - 1;
        long sign = signBit() ? 1L << (fractionBits + exponentBits) : 0;
        long infinity = ((1L << exponentBits) - 1) << fractionBits;
        if (isNaN()) {
            return infinity | (1L << (fractionBits - 1));
        }
        if (isInfinite()) {
            return sign | infinity;
        }
        long exponent = encodedExponent() - BIAS;
        int minimumScale = emin - fractionBits;
        if (exponent > emax) {
            return sign | infinity;
        }
        if (exponent < minimumScale - 1L) {
            return sign;
        }
        int discarded = Math.max((int) (Math.max(exponent - fractionBits, minimumScale)
                - exponent + FRACTION_BITS), 0);
        long rounded = shiftedMagnitudeWord(discarded);
        if ((shiftedMagnitudeWord(discarded - 1) & 1) != 0
                && ((rounded & 1) != 0 || anyLow(discarded - 1))) {
            rounded++;
        }
        if (rounded == 0) {
            return sign;
        }
        exponent = Math.max(exponent - fractionBits, minimumScale) + 63 - Long.numberOfLeadingZeros(rounded);
        if (exponent > emax) {
            return sign | infinity;
        }
        long encoded = exponent < emin ? 0 : exponent + emax;
        return sign | (encoded << fractionBits) | (rounded & ((1L << fractionBits) - 1));
    }

    private long shiftedMagnitudeWord(int distance) {
        int group = distance >> 6;
        int bits = distance & 63;
        long low = group >= WORDS ? 0 : magnitudeWord(group);
        if (bits == 0) {
            return low;
        }
        long high = group + 1 >= WORDS ? 0 : magnitudeWord(group + 1);
        return (low >>> bits) | (high << (64 - bits));
    }

    private boolean anyLow(int count) {
        int whole = Math.min(count >>> 6, WORDS);
        for (int i = 0; i < whole; i++) {
            if (magnitudeWord(i) != 0) {
                return true;
            }
        }
        int bits = count & 63;
        return whole < WORDS && bits != 0 && (magnitudeWord(whole) & ((1L << bits) - 1)) != 0;
    }

    @Override
    public int toInt() {
        return (int) toIntegral(32);
    }

    @Override
    public long toLong() {
        return toIntegral(64);
    }

    private long toIntegral(int width) {
        long minimum = width == 64 ? Long.MIN_VALUE : Integer.MIN_VALUE;
        long maximum = width == 64 ? Long.MAX_VALUE : Integer.MAX_VALUE;
        if (isNaN()) {
            return 0;
        }
        if (isInfinite()) {
            return signBit() ? minimum : maximum;
        }
        long exponent = encodedExponent() - BIAS;
        if (exponent >= width - 1L) {
            return signBit() ? minimum : maximum;
        }
        if (exponent < 0) {
            return 0;
        }
        long result = shiftedMagnitudeWord((int) (FRACTION_BITS - exponent));
        return signBit() ? -result : result;
    }

    @Override
    public String toString() {
        return Binary1280Decimal.format(this, false);
    }

    @Override
    public String toString(int fractionDigits) {
        return Binary1280Decimal.format(this, false, fractionDigits);
    }

    @Override
    public String toScientificString() {
        return Binary1280Decimal.format(this, true);
    }

    @Override
    public String toScientificString(int fractionDigits) {
        return Binary1280Decimal.format(this, true, fractionDigits);
    }
}
