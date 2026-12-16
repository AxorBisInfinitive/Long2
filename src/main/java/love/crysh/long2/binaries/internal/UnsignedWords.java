package love.crysh.long2.binaries.internal;

import java.util.Arrays;

/**
 * 无符号幅值的最低 long 组位于索引零，规范化幅值的零使用空数组；分段工作区按各方法约定保留高零组。
 * 返回结果的运算不修改输入；原地辅助方法只接受调用方独占的工作区。
 */
public final class UnsignedWords {
    private static final long DIGIT_MASK = 0xffff_ffffL;
    private static final long DIGIT_BASE = 0x1_0000_0000L;
    private static final int SQRT_WORDS = 4;

    private UnsignedWords() {
    }

    public record Division(long[] quotient, long[] remainder) {
    }

    public static long[] trim(long[] value) {
        int length = length(value);
        return length == value.length ? value : Arrays.copyOf(value, length);
    }

    private static int length(long[] value) {
        int length = value.length;
        while (length > 0 && value[length - 1] == 0) {
            length--;
        }
        return length;
    }

    public static long word(long[] value, int index) {
        return index < value.length ? value[index] : 0L;
    }

    public static int bitLength(long[] value) {
        int length = length(value);
        return length == 0 ? 0 : (length - 1) * 64 + 64 - Long.numberOfLeadingZeros(value[length - 1]);
    }

    public static boolean bit(long[] value, long index) {
        return index >= 0 && index / 64 < value.length
                && (value[(int) (index / 64)] & (1L << (index & 63))) != 0;
    }

    /** 检查低 count 位，不按数组宽度对 count 取模。 */
    public static boolean anyLow(long[] value, long count) {
        if (count <= 0) {
            return false;
        }
        int whole = (int) Math.min(count / 64, value.length);
        for (int i = 0; i < whole; i++) {
            if (value[i] != 0) {
                return true;
            }
        }
        int bits = (int) (count & 63);
        return whole < value.length && bits != 0 && (value[whole] & ((1L << bits) - 1)) != 0;
    }

    public static int compare(long[] a, long[] b) {
        int al = length(a), bl = length(b);
        if (al != bl) {
            return Integer.compare(al, bl);
        }
        for (int i = al - 1; i >= 0; i--) {
            int result = Long.compareUnsigned(a[i], b[i]);
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    /** 比较 a 与 b 左移 shift 位后的值，shift 不为负，不物化移位结果。 */
    public static int compareShifted(long[] a, long[] b, int shift) {
        int aBits = bitLength(a), bBits = bitLength(b) + shift;
        if (aBits != bBits) {
            return Integer.compare(aBits, bBits);
        }
        int whole = shift >>> 6, bits = shift & 63;
        int length = (aBits + 63) >>> 6;
        for (int index = length - 1; index >= 0; index--) {
            int result = Long.compareUnsigned(word(a, index), shiftedWord(b, index - whole, bits));
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    /** 返回 value 第 index 组与下一组高位拼接后左移 bits 位的结果，bits 为零时只取该组，范围外补零。 */
    private static long shiftedWord(long[] value, int index, int bits) {
        if (index < 0) {
            return 0L;
        }
        long low = word(value, index);
        if (bits == 0) {
            return low;
        }
        return (low << bits) | (index == 0 ? 0L : word(value, index - 1) >>> (64 - bits));
    }

    /** 调用方保证 a 不小于 b，结果不包含额外的符号扩展位。 */
    public static long[] subtract(long[] a, long[] b) {
        long[] result = new long[a.length];
        long borrow = 0;
        for (int i = 0; i < a.length; i++) {
            long bv = word(b, i);
            long difference = a[i] - bv;
            result[i] = difference - borrow;
            borrow = Long.compareUnsigned(a[i], bv) < 0 || Long.compareUnsigned(difference, borrow) < 0 ? 1 : 0;
        }
        return trim(result);
    }

    public static long[] left(long[] value, int count) {
        if (count == 0 || value.length == 0) {
            return value;
        }
        int whole = count / 64, bits = count & 63;
        long[] result = new long[value.length + whole + (bits == 0 ? 0 : 1)];
        for (int i = 0; i < value.length; i++) {
            result[i + whole] |= value[i] << bits;
            if (bits != 0) {
                result[i + whole + 1] |= value[i] >>> (64 - bits);
            }
        }
        return trim(result);
    }

    /** 保留低 count 位，结果可能借用输入，但不会修改输入。 */
    public static long[] lowBits(long[] value, int count) {
        if (count == 0) {
            return new long[0];
        }
        if (count >= bitLength(value)) {
            return value;
        }
        long[] result = Arrays.copyOf(value, (count + 63) / 64);
        int bits = count & 63;
        if (bits != 0) {
            result[result.length - 1] &= (1L << bits) - 1;
        }
        return trim(result);
    }

    public static long[] multiply(long[] a, long[] b) {
        long[] result = new long[a.length + b.length];
        for (int i = 0; i < a.length; i++) {
            long carry = 0;
            for (int j = 0; j < b.length; j++) {
                long low = a[i] * b[j];
                long high = Math.unsignedMultiplyHigh(a[i], b[j]);
                long sum = low + result[i + j];
                high += Long.compareUnsigned(sum, low) < 0 ? 1 : 0;
                long next = sum + carry;
                high += Long.compareUnsigned(next, sum) < 0 ? 1 : 0;
                result[i + j] = next;
                carry = high;
            }
            result[i + b.length] = carry;
        }
        return trim(result);
    }

    public static Division divide(long[] numerator, long[] denominator) {
        int distance = divisionDistance(numerator, denominator);
        if (distance < 0) {
            return new Division(new long[0], numerator);
        }
        if (distance == 0) {
            int comparison = compare(numerator, denominator);
            if (comparison < 0) {
                return new Division(new long[0], numerator);
            }
            if (comparison == 0) {
                return new Division(new long[] {1}, new long[0]);
            }
        }
        int denominatorBits = bitLength(denominator);
        // 616 位除数配 615 或 616 位距离是最常见的形状，定长实现让 C2 展开内层乘减并消去越界检查。
        if (denominatorBits == 616 && (distance == 615 || distance == 616)) {
            return divideWideTenGroups(numerator, denominator);
        }
        if (denominatorBits == 1252 && (distance == 1251 || distance == 1252)) {
            return divideWideTwentyGroups(numerator, denominator, 0);
        }
        if (distance >= 1 && denominatorBits > 64) {
            return divideWide(numerator, denominator, distance, denominatorBits);
        }
        if (denominatorBits > 32 && denominatorBits <= 64 && distance >= 64) {
            return divideWideOneGroup(numerator, denominator[0], distance, denominatorBits, 0);
        }
        long[] quotient = new long[distance / 64 + 1];
        long[] remainder = divideRemainder(numerator, denominator, distance, quotient);
        return new Division(trim(quotient), remainder);
    }

    /** 计算 {@code (numerator << shift) / denominator} 的商余数，调用方保证 shift 非负。 */
    public static Division divideShifted(long[] numerator, int shift, long[] denominator) {
        if (shift == 0) {
            return divide(numerator, denominator);
        }
        int numeratorBits = bitLength(numerator), denominatorBits = bitLength(denominator);
        int distance = numeratorBits + shift - denominatorBits;
        if (numeratorBits != 0) {
            if (denominatorBits == 1252 && (distance == 1251 || distance == 1252)) {
                return divideWideTwentyGroups(numerator, denominator, shift);
            }
            if (denominatorBits > 32 && denominatorBits <= 64 && distance >= 64) {
                return divideWideOneGroup(numerator, denominator[0], distance, denominatorBits, shift);
            }
        }
        if (numeratorBits == 0 || distance < 1 || denominatorBits <= 64
                || denominatorBits == 616 && (distance == 615 || distance == 616)) {
            return divide(left(numerator, shift), denominator);
        }
        long[] quotient = new long[distance / 64 + 1];
        long[] remainder = reduceWide(numerator, denominator, distance, denominatorBits, quotient, shift);
        return new Division(trim(quotient), remainder);
    }

    /** Return only the residue. */
    public static long[] remainder(long[] numerator, long[] denominator) {
        return remainder(numerator, denominator, null);
    }

    /** If requested, also write the low word of the corrected quotient. */
    public static long[] remainder(long[] numerator, long[] denominator, long[] quotientLow) {
        int distance = divisionDistance(numerator, denominator);
        if (quotientLow != null) {
            quotientLow[0] = 0;
        }
        if (distance < 0) {
            return numerator;
        }
        if (distance == 0) {
            int comparison = compare(numerator, denominator);
            if (comparison < 0) {
                return numerator;
            }
            if (quotientLow != null) {
                quotientLow[0] = 1;
            }
            return comparison == 0 ? new long[0] : subtract(numerator, denominator);
        }
        int denominatorBits = bitLength(denominator);
        if (denominatorBits == 616 && (distance == 615 || distance == 616)) {
            return reduceWideTenGroups(numerator, denominator, quotientLow);
        }
        if (denominatorBits > 64) {
            return reduceWide(numerator, denominator, distance, denominatorBits, quotientLow);
        }
        // The 32-bit kernel is retained for short divisors.
        return divideRemainder(numerator, denominator, distance, quotientLow);
    }

    private static int divisionDistance(long[] numerator, long[] denominator) {
        int denominatorBits = bitLength(denominator);
        if (denominatorBits == 0) {
            throw new ArithmeticException("Unsigned division by zero");
        }
        return bitLength(numerator) - denominatorBits;
    }

    /**
     * 除数为 616 位、分子比它长 615 或 616 位。规范化后占十组与二十组，商至多 617 位。
     * 组数与移位取常数，C2 才能展开乘减循环并消去越界检查。
     */
    private static Division divideWideTenGroups(long[] numerator, long[] denominator) {
        long[] quotient = new long[10];
        long[] remainder = reduceWideTenGroups(numerator, denominator, quotient);
        return new Division(trim(quotient), remainder);
    }

    private static long[] reduceWideTenGroups(long[] numerator, long[] denominator, long[] quotient) {
        long[] dividend = normalizedWide(numerator, 20, 24, 20);
        long[] divisor = normalizedWide(denominator, 10, 24, 10);
        divideWideTenGroupsInPlace(dividend, divisor, quotient);

        long[] remainder = new long[10];
        for (int i = 0; i < 9; i++) {
            remainder[i] = (dividend[i] >>> 24) | (dividend[i + 1] << 40);
        }
        remainder[9] = dividend[9] >>> 24;
        return trim(remainder);
    }

    /**
     * 开方专用的只求商入口。首轮后的估值为 616 位，分子为 1231 或 1232 位。
     * 三个工作区由调用方独占，每轮完整覆盖。
     */
    public static void sqrtQuotient(long[] radicand, long[] root, long[] dividend, long[] divisor, long[] quotient) {
        normalizeWideInto(radicand, 20, 24, dividend);
        normalizeWideInto(root, 10, 24, divisor);
        divideWideTenGroupsInPlace(dividend, divisor, quotient);
    }

    private static void divideWideTenGroupsInPlace(long[] dividend, long[] divisor, long[] quotient) {
        long top = divisor[9], second = divisor[8];
        long reciprocal = wideReciprocal(top);
        // 最高十组小于除数，商的第十一组为零，直接从第十组开始。
        for (int j = 9; j >= 0; j--) {
            long estimate = trialQuotient(dividend[j + 10], dividend[j + 9], dividend[j + 8], top, second, reciprocal);
            if (estimate != 0 && subtractProductWide(dividend, j, divisor, estimate, 10)) {
                estimate--;
                addBackWide(dividend, j, divisor, 10);
            }
            if (quotient != null && j < quotient.length) {
                quotient[j] = estimate;
            }
        }
    }

    /** 1252 位除数左移 28 位后占二十个满组，规范化分子不超过 2532 位。 */
    private static Division divideWideTwentyGroups(long[] numerator, long[] denominator, int numeratorShift) {
        long[] dividend = numeratorShift == 0 ? normalizedWide(numerator, 40, 28, 40)
                : normalizedShiftedNumerator(numerator, numeratorShift + 28, 40);
        long[] divisor = normalizedWide(denominator, 20, 28, 20);
        long[] quotient = new long[20];
        long top = divisor[19], second = divisor[18];
        long reciprocal = wideReciprocal(top);
        for (int j = 19; j >= 0; j--) {
            long estimate = trialQuotient(dividend[j + 20], dividend[j + 19], dividend[j + 18], top, second, reciprocal);
            if (estimate != 0 && subtractProductWide(dividend, j, divisor, estimate, 20)) {
                estimate--;
                addBackWide(dividend, j, divisor, 20);
            }
            quotient[j] = estimate;
        }
        long[] remainder = new long[20];
        for (int i = 0; i < 19; i++) {
            remainder[i] = (dividend[i] >>> 28) | (dividend[i + 1] << 36);
        }
        remainder[19] = dividend[19] >>> 28;
        return new Division(trim(quotient), trim(remainder));
    }

    /**
     * 除数多于一组，分子位长比除数多 distance 位。组数与移位由位长决定，带高零组的输入同样成立。
     * 规范化后除数恰好填满 groups 组，商至多 {@code distance / 64 + 1} 组。
     */
    private static Division divideWide(long[] numerator, long[] denominator, int distance, int denominatorBits) {
        long[] quotient = new long[distance / 64 + 1];
        long[] remainder = reduceWide(numerator, denominator, distance, denominatorBits, quotient);
        return new Division(trim(quotient), remainder);
    }

    private static long[] reduceWide(long[] numerator, long[] denominator, int distance,
            int denominatorBits, long[] quotient) {
        return reduceWide(numerator, denominator, distance, denominatorBits, quotient, 0);
    }

    private static long[] reduceWide(long[] numerator, long[] denominator, int distance,
            int denominatorBits, long[] quotient, int numeratorShift) {
        int groups = (denominatorBits + 63) / 64;
        int shift = groups * 64 - denominatorBits;
        int quotientGroups = distance / 64 + 1;
        int numeratorGroups = (denominatorBits + distance + 63) / 64;
        long[] divisor = normalizedWide(denominator, groups, shift, groups);
        int capacity = quotientGroups + groups + 1;
        long[] dividend = numeratorShift == 0 ? normalizedWide(numerator, numeratorGroups, shift, capacity)
                : normalizedShiftedNumerator(numerator, numeratorShift + shift, capacity);
        long top = divisor[groups - 1], second = divisor[groups - 2];
        long reciprocal = wideReciprocal(top);
        // 最高 groups 组小于除数，商在更高位为零，直接从最高商组开始。
        for (int j = quotientGroups - 1; j >= 0; j--) {
            long estimate = trialQuotient(dividend[j + groups], dividend[j + groups - 1],
                    dividend[j + groups - 2], top, second, reciprocal);
            if (estimate != 0 && subtractProductWide(dividend, j, divisor, estimate, groups)) {
                estimate--;
                addBackWide(dividend, j, divisor, groups);
            }
            if (quotient != null && j < quotient.length) {
                quotient[j] = estimate;
            }
        }

        long[] remainder = new long[groups];
        if (shift == 0) {
            System.arraycopy(dividend, 0, remainder, 0, groups);
        } else {
            for (int i = 0; i < groups - 1; i++) {
                remainder[i] = (dividend[i] >>> shift) | (dividend[i + 1] << (64 - shift));
            }
            remainder[groups - 1] = dividend[groups - 1] >>> shift;
        }
        return trim(remainder);
    }

    /** 分子已知要左移，再合并除数的规范化位移，直接写入除法工作区。 */
    private static long[] normalizedShiftedNumerator(long[] numerator, int shift, int capacity) {
        long[] result = new long[capacity];
        int whole = shift >>> 6;
        int bits = shift & 63;
        int sourceLength = length(numerator);
        int count = Math.min(sourceLength, capacity - whole);
        if (count <= 0) {
            return result;
        }
        if (bits == 0) {
            System.arraycopy(numerator, 0, result, whole, count);
            return result;
        }
        long carry = 0;
        for (int i = 0; i < count; i++) {
            long word = numerator[i];
            result[whole + i] = (word << bits) | carry;
            carry = word >>> (64 - bits);
        }
        if (whole + count < capacity) {
            result[whole + count] = carry;
        }
        return result;
    }

    /**
     * Möller–Granlund 2/1 估商，用高两组与更高一组把单组商修正到精确值。
     * 除数的最高组已规范化，估商最多比精确值大一，由第二组比较与完整乘减后的回加兜住。
     */
    private static long trialQuotient(long high, long next, long lower, long top, long second, long reciprocal) {
        long estimate, residual;
        boolean residualCarry;
        if (high == top) {
            estimate = -1L;
            residual = next + top;
            residualCarry = Long.compareUnsigned(residual, next) < 0;
        } else {
            // 以估商乘积的小数部分判定单组余数是否回绕。
            long product = high * reciprocal;
            long fraction = product + next;
            long carry = Long.compareUnsigned(fraction, product) < 0 ? 1L : 0L;
            estimate = Math.unsignedMultiplyHigh(high, reciprocal) + high + carry + 1;
            residual = next - estimate * top;
            if (Long.compareUnsigned(residual, fraction) > 0) {
                estimate--;
                residual += top;
            }
            if (Long.compareUnsigned(residual, top) >= 0) {
                estimate++;
                residual -= top;
            }
            residualCarry = false;
        }
        while (!residualCarry) {
            long productHigh = Math.unsignedMultiplyHigh(estimate, second);
            int comparison = Long.compareUnsigned(productHigh, residual);
            if (comparison < 0 || comparison == 0 && Long.compareUnsigned(estimate * second, lower) <= 0) {
                break;
            }
            estimate--;
            long previous = residual;
            residual += top;
            residualCarry = Long.compareUnsigned(residual, previous) < 0;
        }
        return estimate;
    }

    /**
     * 左移 shift 位写入恰好 capacity 组，只读源数组的前 length 组。
     * 除数的容量取 groups，此时移位不产生进位；分子的容量多出一组承接进位。
     */
    private static long[] normalizedWide(long[] value, int length, int shift, int capacity) {
        long[] result = new long[capacity];
        normalizeWideInto(value, length, shift, result);
        return result;
    }

    private static void normalizeWideInto(long[] value, int length, int shift, long[] result) {
        if (shift == 0) {
            System.arraycopy(value, 0, result, 0, length);
            return;
        }
        long carry = 0;
        for (int i = 0; i < length; i++) {
            long current = value[i];
            result[i] = (current << shift) | carry;
            carry = current >>> (64 - shift);
        }
        if (length < result.length) {
            result[length] = carry;
        }
    }

    /** floor((2^128-1)/top)-2^64 等于无符号双组数 (~top, -1) 除以 top 的商。 */
    private static long wideReciprocal(long top) {
        long upper = top >>> 32, lower = top & DIGIT_MASK;
        long residual = ~top;
        long high = divideTwoDigitQuotient(residual, DIGIT_MASK, upper, lower);
        residual = ((residual << 32) | DIGIT_MASK) - high * top;
        long low = divideTwoDigitQuotient(residual, DIGIT_MASK, upper, lower);
        return (high << 32) | low;
    }

    /** Immutable wide division keeps its original per-word borrow sequence. */
    private static boolean subtractProductWide(long[] dividend, int offset, long[] divisor, long estimate, int length) {
        long borrow = 0;
        for (int i = 0; i < length; i++) {
            long word = divisor[i];
            long low = estimate * word, high = Math.unsignedMultiplyHigh(estimate, word);
            long current = dividend[offset + i];
            long difference = current - low;
            dividend[offset + i] = difference - borrow;
            long productBorrow = Long.compareUnsigned(current, low) < 0 ? 1L : 0L;
            long incomingBorrow = Long.compareUnsigned(difference, borrow) < 0 ? 1L : 0L;
            borrow = high + productBorrow + incomingBorrow;
        }
        long high = dividend[offset + length];
        dividend[offset + length] = high - borrow;
        return Long.compareUnsigned(high, borrow) < 0;
    }

    /** Offset workspace division keeps a separate kernel for its compact in-place storage. */
    private static boolean subtractProductWideInto(long[] dividend, int offset, long[] divisor,
            int divisorOffset, long estimate, int length) {
        long borrow = 0;
        for (int i = 0; i < length; i++) {
            long word = divisor[divisorOffset + i];
            long low = estimate * word, high = Math.unsignedMultiplyHigh(estimate, word);
            long current = dividend[offset + i];
            long difference = current - low;
            dividend[offset + i] = difference - borrow;
            long productBorrow = Long.compareUnsigned(current, low) < 0 ? 1L : 0L;
            long incomingBorrow = Long.compareUnsigned(difference, borrow) < 0 ? 1L : 0L;
            borrow = high + productBorrow + incomingBorrow;
        }
        long high = dividend[offset + length];
        dividend[offset + length] = high - borrow;
        return Long.compareUnsigned(high, borrow) < 0;
    }

    private static void addBackWide(long[] dividend, int offset, long[] divisor, int length) {
        long carry = 0;
        for (int i = 0; i < length; i++) {
            long current = dividend[offset + i];
            long sum = current + divisor[i], result = sum + carry;
            dividend[offset + i] = result;
            carry = Long.compareUnsigned(sum, current) < 0 || Long.compareUnsigned(result, sum) < 0 ? 1 : 0;
        }
        dividend[offset + length] += carry;
    }

    private static void addBackWide(long[] dividend, int offset, long[] divisor, int divisorOffset, int length) {
        long carry = 0;
        for (int i = 0; i < length; i++) {
            long current = dividend[offset + i];
            long sum = current + divisor[divisorOffset + i], result = sum + carry;
            dividend[offset + i] = result;
            carry = Long.compareUnsigned(sum, current) < 0 || Long.compareUnsigned(result, sum) < 0 ? 1L : 0L;
        }
        dividend[offset + length] += carry;
    }

    /**
     * Writes the remainder in the first divisor-sized portion of {@code dividend}, and returns
     * the low quotient word. A nonnegative quotient offset also writes the full quotient.
     * All active workspace ranges are disjoint from the input ranges and each other. For wide
     * paths, normalized needs {@code divisorGroups} words; other paths ignore that offset.
     * See {@link #divideLongWorkspace(int, int, boolean)} for the combined scratch size.
     * A full-quotient caller clears any high words beyond the written groups. The numerator
     * and denominator lengths are in bits, and denominatorBits is positive. digitWork is needed
     * only for DIGIT_WIDE, with room for the normalized numerator, its guard, and the divisor.
     */
    public static long divideInto(long[] w, int numerator, int numeratorBits, int numeratorShift,
            int denominator, int denominatorBits, int dividend, int normalized, int quotient, int[] digitWork) {
        int groups = (denominatorBits + 63) >>> 6;
        int distance = numeratorBits == 0 ? -1 : numeratorBits + numeratorShift - denominatorBits;
        int numeratorGroups = (numeratorBits + 63) >>> 6;
        if (distance == 0) {
            writeShifted(w, numerator, numeratorGroups, numeratorShift, dividend, groups);
            int order = 0;
            for (int i = groups - 1; i >= 0 && order == 0; i--) {
                order = Long.compareUnsigned(w[dividend + i], w[denominator + i]);
            }
            if (order == 0) {
                Arrays.fill(w, dividend, dividend + groups, 0);
                if (quotient >= 0) {
                    w[quotient] = 1;
                }
                return 1;
            }
            if (order < 0) {
                if (quotient >= 0) {
                    w[quotient] = 0;
                }
                return 0;
            }
            if (quotient < 0) {
                long borrow = 0;
                for (int i = 0; i < groups; i++) {
                    long x = w[dividend + i], y = w[denominator + i];
                    long difference = x - y;
                    w[dividend + i] = difference - borrow;
                    borrow = Long.compareUnsigned(x, y) < 0 || Long.compareUnsigned(difference, borrow) < 0 ? 1 : 0;
                }
                return 1;
            }
        }
        int quotientGroups = distance < 0 ? 0 : (distance >>> 6) + 1;
        if (distance < 0) {
            writeShifted(w, numerator, numeratorGroups, numeratorShift, dividend, groups);
            if (quotient >= 0) {
                w[quotient] = 0;
            }
            return 0;
        }
        return switch (divisionPath(denominatorBits, distance, quotient >= 0)) {
            case DIGIT -> divideDigitInto(w, numerator, numeratorGroups, numeratorShift, w[denominator],
                    numeratorBits + numeratorShift, dividend, quotient, quotientGroups);
            case DIGIT_WIDE -> divideDigitsInto(w, numerator, numeratorGroups, numeratorShift,
                    denominator, denominatorBits, distance, dividend, quotient, quotientGroups, digitWork);
            case WORD -> divideWordInto(w, numerator, numeratorGroups, numeratorShift, w[denominator],
                    denominatorBits, dividend, quotient, quotientGroups);
            case TEN -> divideWideInto(w, numerator, numeratorGroups, numeratorShift, denominator,
                    dividend, normalized, quotient, 10, 10, 24, 20);
            case TWENTY -> divideWideInto(w, numerator, numeratorGroups, numeratorShift, denominator,
                    dividend, normalized, quotient, 20, 20, 28, 40);
            case WIDE -> divideWideInto(w, numerator, numeratorGroups, numeratorShift, denominator,
                    dividend, normalized, quotient, quotientGroups, groups, groups * Long.SIZE - denominatorBits,
                    quotientGroups + groups + 1);
        };
    }

    enum DivisionPath { DIGIT, DIGIT_WIDE, WORD, TEN, TWENTY, WIDE }

    /** The caller has ruled out the smaller/equal fast exits. Mirrors divide and remainder. */
    static DivisionPath divisionPath(int denominatorBits, int distance, boolean fullQuotient) {
        if (denominatorBits == 616 && (distance == 615 || distance == 616)) {
            return DivisionPath.TEN;
        }
        if (fullQuotient && denominatorBits == 1252 && (distance == 1251 || distance == 1252)) {
            return DivisionPath.TWENTY;
        }
        if (denominatorBits > 64 && distance > 0) {
            return DivisionPath.WIDE;
        }
        if (fullQuotient && denominatorBits > 32 && denominatorBits <= 64 && distance >= 64) {
            return DivisionPath.WORD;
        }
        return denominatorBits <= 32 ? DivisionPath.DIGIT : DivisionPath.DIGIT_WIDE;
    }

    /**
     * Words for the dividend (including the remainder), followed by the normalized divisor if
     * needed. Pass a negative distance for a smaller/equal-operand exit already decided by comparison.
     */
    public static int divideLongWorkspace(int denominatorBits, int distance, boolean fullQuotient) {
        int groups = (denominatorBits + 63) >>> 6;
        if (distance < 0 || distance == 0 && !fullQuotient) {
            return groups;
        }
        return switch (divisionPath(denominatorBits, distance, fullQuotient)) {
            case TEN -> 20 + 10;
            case TWENTY -> 40 + 20;
            case WIDE -> (distance >>> 6) + 1 + 2 * groups + 1;
            default -> groups;
        };
    }

    /** Scratch for a possible 32-bit normalization path; zero for other shapes. */
    public static int divideDigitWorkspace(int denominatorBits, int distance, boolean fullQuotient) {
        return distance >= 0 && (distance != 0 || fullQuotient)
                && divisionPath(denominatorBits, distance, fullQuotient) == DivisionPath.DIGIT_WIDE
                ? ((denominatorBits + distance + 31) >>> 5) + 1 + ((denominatorBits + 31) >>> 5)
                : 0;
    }

    private static long divideWideInto(long[] w, int numerator, int numeratorGroups, int numeratorShift,
            int denominator, int dividend, int normalized, int quotient, int quotientGroups,
            int groups, int shift, int capacity) {
        writeShifted(w, denominator, groups, shift, normalized, groups);
        writeShifted(w, numerator, numeratorGroups, numeratorShift + shift, dividend, capacity);
        long estimate = divideNormalizedInto(w, dividend, normalized, quotient, quotientGroups, groups);
        if (shift != 0) {
            for (int i = 0; i < groups - 1; i++) {
                int at = dividend + i;
                w[at] = (w[at] >>> shift) | (w[at + 1] << (64 - shift));
            }
            w[dividend + groups - 1] >>>= shift;
        }
        return estimate;
    }

    private static long divideDigitInto(long[] w, int numerator, int groups, int shift, long divisor,
            int bits, int dividend, int quotient, int quotientGroups) {
        int digits = (bits + 31) >>> 5;
        long reciprocal = Long.divideUnsigned(-1L, divisor);
        long remainder = 0, quotientWord = 0;
        for (int i = digits - 1; i >= 0; i--) {
            long pair = (remainder << 32) | shiftedDigit(w, numerator, groups, i, shift);
            long current = Math.unsignedMultiplyHigh(pair, reciprocal);
            remainder = pair - current * divisor;
            if (remainder >= divisor) {
                current++;
                remainder -= divisor;
            }
            quotientWord = writeQuotientDigit(w, quotient, quotientGroups, i, current, quotientWord);
        }
        w[dividend] = remainder;
        return quotientWord;
    }

    private static long divideWordInto(long[] w, int numerator, int numeratorGroups, int numeratorShift, long divisor,
            int denominatorBits, int dividend, int quotient, int quotientGroups) {
        int shift = 64 - denominatorBits, combinedShift = numeratorShift + shift;
        long normalized = divisor << shift, reciprocal = wideReciprocal(normalized);
        long remainder = shiftedRangeWord(w, numerator, numeratorGroups, quotientGroups, combinedShift);
        long estimate = 0;
        for (int i = quotientGroups - 1; i >= 0; i--) {
            long next = shiftedRangeWord(w, numerator, numeratorGroups, i, combinedShift);
            long product = remainder * reciprocal, fraction = product + next;
            long carry = Long.compareUnsigned(fraction, product) < 0 ? 1L : 0L;
            estimate = Math.unsignedMultiplyHigh(remainder, reciprocal) + remainder + carry + 1;
            remainder = next - estimate * normalized;
            if (Long.compareUnsigned(remainder, fraction) > 0) {
                estimate--;
                remainder += normalized;
            }
            if (Long.compareUnsigned(remainder, normalized) >= 0) {
                estimate++;
                remainder -= normalized;
            }
            w[quotient + i] = estimate;
        }
        w[dividend] = remainder >>> shift;
        return estimate;
    }

    private static long divideDigitsInto(long[] w, int numerator, int numeratorGroups, int numeratorShift,
            int denominator, int denominatorBits, int distance, int dividend, int quotient, int quotientGroups,
            int[] digits) {
        int n = (denominatorBits + distance + 31) >>> 5, d = (denominatorBits + 31) >>> 5;
        int divisor = n + 1, shift = d * 32 - denominatorBits;
        for (int i = 0; i <= n; i++) {
            digits[i] = (int) shiftedDigit(w, numerator, numeratorGroups, i, numeratorShift + shift);
        }
        for (int i = 0; i < d; i++) {
            digits[divisor + i] = (int) shiftedDigit(w, denominator, (denominatorBits + 63) >>> 6, i, shift);
        }
        long top = digits[divisor + d - 1] & DIGIT_MASK, second = digits[divisor + d - 2] & DIGIT_MASK;
        long reciprocal = Long.divideUnsigned(-1L, top), quotientWord = 0;
        for (int j = n - d; j >= 0; j--) {
            long high = digits[j + d] & DIGIT_MASK, next = digits[j + d - 1] & DIGIT_MASK;
            long estimate, residual;
            if (high == top) {
                estimate = DIGIT_MASK;
                residual = next + top;
            } else {
                long pair = (high << 32) | next;
                estimate = Math.unsignedMultiplyHigh(pair, reciprocal);
                residual = pair - estimate * top;
                if (residual >= top) {
                    estimate++;
                    residual -= top;
                }
            }
            long lower = digits[j + d - 2] & DIGIT_MASK;
            while (residual < DIGIT_BASE && Long.compareUnsigned(estimate * second, (residual << 32) | lower) > 0) {
                estimate--;
                residual += top;
            }
            if (estimate != 0 && subtractDigits(digits, j, divisor, d, estimate)) {
                estimate--;
                long carry = 0;
                for (int i = 0; i < d; i++) {
                    long sum = (digits[j + i] & DIGIT_MASK) + (digits[divisor + i] & DIGIT_MASK) + carry;
                    digits[j + i] = (int) sum;
                    carry = sum >>> 32;
                }
                digits[j + d] += (int) carry;
            }
            quotientWord = writeQuotientDigit(w, quotient, quotientGroups, j, estimate, quotientWord);
        }
        for (int i = 0; i < d; i += 2) {
            long word = remainderDigit(digits, d, i, shift);
            if (i + 1 < d) {
                word |= remainderDigit(digits, d, i + 1, shift) << 32;
            }
            w[dividend + (i >>> 1)] = word;
        }
        return quotientWord;
    }

    private static boolean subtractDigits(int[] words, int offset, int divisor, int length, long estimate) {
        if (length == 20) {
            return subtractProduct20(words, offset, words, divisor, estimate);
        }
        long borrow = 0;
        for (int i = 0; i < length; i++) {
            long product = estimate * (words[divisor + i] & DIGIT_MASK);
            long difference = (words[offset + i] & DIGIT_MASK) - (product & DIGIT_MASK) - borrow;
            words[offset + i] = (int) difference;
            borrow = (product >>> 32) - (difference >> 32);
        }
        long high = words[offset + length] & DIGIT_MASK;
        words[offset + length] = (int) (high - borrow);
        return high < borrow;
    }

    private static long remainderDigit(int[] digits, int length, int index, int shift) {
        long value = (digits[index] & DIGIT_MASK) >>> shift;
        if (shift != 0 && index + 1 < length) {
            value |= (long) digits[index + 1] << (32 - shift);
        }
        return value & DIGIT_MASK;
    }

    // The loops visit digits high to low; commit a word only when its low half is known.
    private static long writeQuotientDigit(long[] w, int quotient, int groups, int index, long digit, long word) {
        if ((index & 1) != 0) {
            return digit << 32;
        }
        word |= digit;
        if (quotient >= 0 && (index >>> 1) < groups) {
            w[quotient + (index >>> 1)] = word;
        }
        return word;
    }

    private static long shiftedDigit(long[] words, int offset, int length, int digit, int shift) {
        return (shiftedRangeWord(words, offset, length, digit >>> 1, shift) >>> ((digit & 1) * 32)) & DIGIT_MASK;
    }

    private static long shiftedRangeWord(long[] words, int offset, int length, int index, int shift) {
        int group = index - (shift >>> 6), bits = shift & 63;
        long word = group >= 0 && group < length ? words[offset + group] : 0;
        long lower = bits != 0 && group > 0 && group <= length ? words[offset + group - 1] >>> (64 - bits) : 0;
        return (word << bits) | lower;
    }

    private static long divideNormalizedInto(long[] w, int dividend, int normalized,
            int quotient, int quotientGroups, int groups) {
        long top = w[normalized + groups - 1], second = groups == 1 ? 0 : w[normalized + groups - 2];
        long reciprocal = wideReciprocal(top);
        long estimate = 0;
        for (int j = quotientGroups - 1; j >= 0; j--) {
            int at = dividend + j;
            estimate = trialQuotient(w[at + groups], w[at + groups - 1],
                    groups == 1 ? 0 : w[at + groups - 2], top, second, reciprocal);
            if (estimate != 0 && subtractProductWideInto(w, at, w, normalized, estimate, groups)) {
                estimate--;
                addBackWide(w, at, w, normalized, groups);
            }
            if (quotient >= 0) {
                w[quotient + j] = estimate;
            }
        }
        return estimate;
    }

    private static void writeShifted(long[] w, int source, int length, int shift, int target, int capacity) {
        int whole = shift >>> 6, bits = shift & 63;
        int leading = Math.min(whole, capacity);
        Arrays.fill(w, target, target + leading, 0);
        int count = Math.min(length, capacity - leading);
        if (bits == 0) {
            System.arraycopy(w, source, w, target + leading, count);
        } else {
            long carry = 0;
            for (int i = 0; i < count; i++) {
                long word = w[source + i];
                w[target + leading + i] = (word << bits) | carry;
                carry = word >>> (64 - bits);
            }
            if (leading + count < capacity) {
                w[target + leading + count++] = carry;
            }
        }
        Arrays.fill(w, target + leading + count, target + capacity, 0);
    }

    /** 规范化后最高除数组至少为 2^31，各轮以高两组估商，再用完整乘减恢复小于除数的余数。 */
    private static long[] divideRemainder(long[] numerator, long[] denominator, int distance, long[] quotient) {
        int denominatorBits = bitLength(denominator);
        int divisorLength = (int) ((denominatorBits + 31L) / 32);
        int dividendLength = (int) ((denominatorBits + (long) distance + 31) / 32);
        if (divisorLength == 1) {
            return divideOneDigit(numerator, denominator[0] & DIGIT_MASK, dividendLength, quotient);
        }
        int shift = Integer.numberOfLeadingZeros(digit(denominator, divisorLength - 1));
        int[] divisor = normalizedDigits(denominator, divisorLength, shift, false);
        int[] dividend = normalizedDigits(numerator, dividendLength, shift, true);
        divideNormalized(dividend, divisor, dividendLength, quotient, 0);
        return remainderWords(dividend, divisorLength, shift);
    }

    /** 除数最高组的 bit 31 为一，分子多一组进位；工作区独占，非空 quotient 从 offset 开始的商区须预先清零。 */
    private static void divideNormalized(int[] dividend, int[] divisor, int dividendLength, long[] quotient, int offset) {
        int divisorLength = divisor.length;
        long top = divisor[divisorLength - 1] & DIGIT_MASK;
        long second = divisor[divisorLength - 2] & DIGIT_MASK;
        long reciprocal = Long.divideUnsigned(-1L, top);
        for (int j = dividendLength - divisorLength; j >= 0; j--) {
            long high = dividend[j + divisorLength] & DIGIT_MASK;
            long next = dividend[j + divisorLength - 1] & DIGIT_MASK;
            long estimate, residual;
            if (high == top) {
                // 两组估商可能达到基数，先钳制到单组上界；residual 允许多出一位。
                estimate = DIGIT_MASK;
                residual = next + top;
            } else {
                long pair = (high << 32) | next;
                // reciprocal = floor((2^64-1)/top)，高半积给出的商至多低一，余数小于 2*top。
                estimate = Math.unsignedMultiplyHigh(pair, reciprocal);
                residual = pair - estimate * top;
                if (residual >= top) {
                    estimate++;
                    residual -= top;
                }
            }
            // residual 达到基数后，右侧已超过任意两组乘积，不再构造会丢失最高位的 pair。
            long lower = dividend[j + divisorLength - 2] & DIGIT_MASK;
            while (residual < DIGIT_BASE && Long.compareUnsigned(estimate * second, (residual << 32) | lower) > 0) {
                estimate--;
                residual += top;
            }
            if (estimate == 0) {
                continue;
            }
            if (subtractProduct(dividend, j, divisor, estimate)) {
                // 高两组的修正未观察更低分组，完整乘减为负时还需将试商减一并回加除数。
                estimate--;
                addBack(dividend, j, divisor);
            }
            if (quotient != null && offset + (j >>> 1) < quotient.length) {
                quotient[offset + (j >>> 1)] |= estimate << ((j & 1) * 32);
            }
        }
    }

    private static long[] divideOneDigit(long[] numerator, long divisor, int length, long[] quotient) {
        long reciprocal = Long.divideUnsigned(-1L, divisor);
        long remainder = 0;
        for (int i = length - 1; i >= 0; i--) {
            long pair = (remainder << 32) | (digit(numerator, i) & DIGIT_MASK);
            // 高半积给出的商至多低一，校正前的余数小于 2*divisor。
            long current = Math.unsignedMultiplyHigh(pair, reciprocal);
            remainder = pair - current * divisor;
            if (remainder >= divisor) {
                current++;
                remainder -= divisor;
            }
            if (quotient != null && (i >>> 1) < quotient.length) {
                quotient[i >>> 1] |= current << ((i & 1) * 32);
            }
        }
        return remainder == 0 ? new long[0] : new long[] {remainder};
    }

    /** 单组除数只需 2/1 估商修正。合并对齐与规范化位移，逐组读取分子。 */
    private static Division divideWideOneGroup(long[] numerator, long divisor, int distance,
            int denominatorBits, int numeratorShift) {
        int shift = 64 - denominatorBits;
        int combinedShift = numeratorShift + shift;
        int whole = combinedShift >>> 6, bits = combinedShift & 63;
        long normalized = divisor << shift;
        long reciprocal = wideReciprocal(normalized);
        long[] quotient = new long[distance / 64 + 1];
        long remainder = shiftedWord(numerator, quotient.length - whole, bits);
        for (int i = quotient.length - 1; i >= 0; i--) {
            long next = shiftedWord(numerator, i - whole, bits);
            long product = remainder * reciprocal;
            long fraction = product + next;
            long carry = Long.compareUnsigned(fraction, product) < 0 ? 1L : 0L;
            long estimate = Math.unsignedMultiplyHigh(remainder, reciprocal) + remainder + carry + 1;
            remainder = next - estimate * normalized;
            if (Long.compareUnsigned(remainder, fraction) > 0) {
                estimate--;
                remainder += normalized;
            }
            if (Long.compareUnsigned(remainder, normalized) >= 0) {
                estimate++;
                remainder -= normalized;
            }
            quotient[i] = estimate;
        }
        return new Division(trim(quotient), remainder == 0 ? new long[0] : new long[] {remainder >>> shift});
    }

    private static int digit(long[] value, int index) {
        return (int) (value[index >>> 1] >>> ((index & 1) * 32));
    }

    /** 左移使最高除数组的 bit 31 为一，分子额外保留一组进位；输入始终只读。 */
    private static int[] normalizedDigits(long[] value, int length, int shift, boolean extra) {
        int[] result = new int[length + (extra ? 1 : 0)];
        normalizedDigits(value, length, shift, result);
        return result;
    }

    private static void normalizedDigits(long[] value, int length, int shift, int[] result) {
        long carry = 0;
        for (int i = 0; i < length; i++) {
            long current = ((digit(value, i) & DIGIT_MASK) << shift) | carry;
            result[i] = (int) current;
            carry = current >>> 32;
        }
        if (result.length > length) {
            result[length] = (int) carry;
        }
    }

    /** 在独占分子窗口内减去完整试商乘积，返回最高组是否发生借位。 */
    private static boolean subtractProduct(int[] dividend, int offset, int[] divisor, long estimate) {
        if (divisor.length == 20) {
            return subtractProduct20(dividend, offset, divisor, estimate);
        }
        long borrow = 0;
        for (int i = 0; i < divisor.length; i++) {
            long product = estimate * (divisor[i] & DIGIT_MASK);
            long current = dividend[offset + i] & DIGIT_MASK;
            long difference = current - (product & DIGIT_MASK) - borrow;
            dividend[offset + i] = (int) difference;
            // 有符号差值可跨过两个基数，算术右移保留完整借位。
            borrow = (product >>> 32) - (difference >> 32);
        }
        long high = dividend[offset + divisor.length] & DIGIT_MASK;
        dividend[offset + divisor.length] = (int) (high - borrow);
        return high < borrow;
    }

    /** 两个十组区间各自从零借位开始，最后把低段的完整借位补入高段。 */
    private static boolean subtractProduct20(int[] dividend, int offset, int[] divisor, long estimate) {
        int middle = offset + 10, end = offset + 20;
        long lowBorrow = 0, highBorrow = 0;
        for (int i = 0; i < 10; i++) {
            long lowProduct = estimate * (divisor[i] & DIGIT_MASK);
            long highProduct = estimate * (divisor[i + 10] & DIGIT_MASK);
            long low = (dividend[offset + i] & DIGIT_MASK) - (lowProduct & DIGIT_MASK) - lowBorrow;
            long high = (dividend[middle + i] & DIGIT_MASK) - (highProduct & DIGIT_MASK) - highBorrow;
            dividend[offset + i] = (int) low;
            dividend[middle + i] = (int) high;
            lowBorrow = (lowProduct >>> 32) - (low >> 32);
            highBorrow = (highProduct >>> 32) - (high >> 32);
        }

        long difference = (dividend[middle] & DIGIT_MASK) - lowBorrow;
        dividend[middle] = (int) difference;
        if (difference < 0) {
            // 补传从高段的第二组开始，穿过整个高段才使最终借位增加一。
            int i = middle + 1;
            for (; i < end; i++) {
                if (dividend[i]-- != 0) {
                    break;
                }
            }
            if (i == end) {
                highBorrow++;
            }
        }

        long high = dividend[end] & DIGIT_MASK;
        dividend[end] = (int) (high - highBorrow);
        return high < highBorrow;
    }

    private static boolean subtractProduct20(int[] dividend, int offset, int[] divisor, int divisorOffset, long estimate) {
        int middle = offset + 10, end = offset + 20;
        long lowBorrow = 0, highBorrow = 0;
        for (int i = 0; i < 10; i++) {
            long lowProduct = estimate * (divisor[divisorOffset + i] & DIGIT_MASK);
            long highProduct = estimate * (divisor[divisorOffset + i + 10] & DIGIT_MASK);
            long low = (dividend[offset + i] & DIGIT_MASK) - (lowProduct & DIGIT_MASK) - lowBorrow;
            long high = (dividend[middle + i] & DIGIT_MASK) - (highProduct & DIGIT_MASK) - highBorrow;
            dividend[offset + i] = (int) low;
            dividend[middle + i] = (int) high;
            lowBorrow = (lowProduct >>> 32) - (low >> 32);
            highBorrow = (highProduct >>> 32) - (high >> 32);
        }
        long difference = (dividend[middle] & DIGIT_MASK) - lowBorrow;
        dividend[middle] = (int) difference;
        if (difference < 0) {
            int i = middle + 1;
            for (; i < end; i++) {
                if (dividend[i]-- != 0) {
                    break;
                }
            }
            if (i == end) {
                highBorrow++;
            }
        }
        long high = dividend[end] & DIGIT_MASK;
        dividend[end] = (int) (high - highBorrow);
        return high < highBorrow;
    }

    private static void addBack(int[] dividend, int offset, int[] divisor) {
        long carry = 0;
        for (int i = 0; i < divisor.length; i++) {
            long sum = (dividend[offset + i] & DIGIT_MASK) + (divisor[i] & DIGIT_MASK) + carry;
            dividend[offset + i] = (int) sum;
            carry = sum >>> 32;
        }
        dividend[offset + divisor.length] += (int) carry;
    }

    private static long[] remainderWords(int[] dividend, int length, int shift) {
        long[] result = new long[(length + 1) / 2];
        remainderWords(dividend, length, shift, result, 0);
        return trim(result);
    }

    /** 完整覆盖 result 从 offset 到结尾的区间，包括最后半组和未使用高组；保留 offset 之前的分组。 */
    private static void remainderWords(int[] dividend, int length, int shift, long[] result, int offset) {
        for (int i = 0; i < length; i++) {
            long current = (dividend[i] & DIGIT_MASK) >>> shift;
            if (shift != 0 && i + 1 < length) {
                current |= (dividend[i + 1] & DIGIT_MASK) << (32 - shift);
            }
            if ((i & 1) == 0) {
                result[offset + (i >>> 1)] = current & DIGIT_MASK;
            } else {
                result[offset + (i >>> 1)] |= (current & DIGIT_MASK) << 32;
            }
        }
        Arrays.fill(result, offset + (length + 1) / 2, result.length, 0L);
    }

    /**
     * 求四个低组在前的幅值分组左移 shift 后的精确整数根和余数。
     * 调用方保证幅值为 1 至 237 位、缩放结果 N 为 473 或 474 位。
     * workspace 为调用方独占的八组数组，完整覆盖前四组为未舍入整数根 S、后四组为余数 R，各区间均低组在前。
     * 返回 R 与 S 的比较结果，满足 {@code N=S²+R} 且 {@code 0<=R<2S+1}；零余数保留四个零组，允许复用含旧数据的工作区。
     * 高 127 或 128 位前缀给出严格上界初值，首轮利用低零位缩减除数，随后最多执行两次分组除法。
     * 初值误差不超过 2^173，两次 Newton 更新后的正误差分别小于 2^109 和 2^-19，向下取整不会低于整数根。
     * 第二次更新若为整数根加一，精确平方根必超过该整数根加二分之一，故下一轮相邻商直接结束。
     */
    public static int sqrtScaled(long w0, long w1, long w2, long w3, int shift, long[] workspace) {
        workspace[0] = 0;
        workspace[1] = 0;
        long prefixLow = scaledWord(w0, w1, w2, w3, 0, shift - 346);
        long prefixHigh = scaledWord(w0, w1, w2, w3, 1, shift - 346);
        long prefixRoot = sqrtUnsigned128(prefixLow, prefixHigh);
        if (prefixRoot * prefixRoot == prefixLow && Math.unsignedMultiplyHigh(prefixRoot, prefixRoot) == prefixHigh) {
            // shift 至少为 236，前缀之外最多剩余 110 个幅值 bit，检查前两组即可确认整个尾部为零。
            int tailBits = 346 - shift;
            if (tailBits <= 0 || (tailBits < 64 ? (w0 & ((1L << tailBits) - 1)) == 0
                    : w0 == 0 && (tailBits == 64 || (w1 & ((1L << (tailBits - 64)) - 1)) == 0))) {
                workspace[2] = prefixRoot << 45;
                workspace[3] = prefixRoot >>> 19;
                Arrays.fill(workspace, SQRT_WORDS, workspace.length, 0L);
                return -1;
            }
        }
        long seed = prefixRoot + 1;
        // seed 的零位模式表示 2^64，左移 173 位后须保留初值的第 238 位。
        workspace[2] = seed << 45;
        workspace[3] = seed == 0 ? 1L << 45 : seed >>> 19;
        long residual = divideSqrtSeed64(w0, w1, w2, w3, shift, seed, workspace);
        if (oneBelow(workspace)) {
            // 初值严格大于精确根，商为 X-1 时已经是整数根；原除法余数为 residual<<173。
            System.arraycopy(workspace, SQRT_WORDS, workspace, 0, SQRT_WORDS);
            workspace[4] = 0;
            workspace[5] = 0;
            workspace[6] = residual << 45;
            workspace[7] = residual >>> 19;
            addMultipleInPlace(workspace, SQRT_WORDS, 0, 1);
            return compareSqrtBlocks(workspace);
        }
        averageInPlace(workspace);
        int[] dividend = new int[16], divisor = new int[8];
        for (;;) {
            int normalization = Integer.numberOfLeadingZeros(digit(workspace, 7));
            normalizedDigits(workspace, 8, normalization, divisor);
            for (int i = 0; i < 8; i++) {
                long current = scaledWord(w0, w1, w2, w3, i, shift + normalization);
                dividend[i * 2] = (int) current;
                dividend[i * 2 + 1] = (int) (current >>> 32);
            }
            Arrays.fill(workspace, SQRT_WORDS, workspace.length, 0L);
            divideNormalized(dividend, divisor, 15, workspace, SQRT_WORDS);
            if (compareSqrtBlocks(workspace) >= 0) {
                // 此时前四组估值就是整数根，商与根之差最多为二；直接恢复 N-S²，无须另算平方。
                int multiple = (int) (workspace[SQRT_WORDS] - workspace[0]);
                remainderWords(dividend, 8, normalization, workspace, SQRT_WORDS);
                if (multiple != 0) {
                    addMultipleInPlace(workspace, SQRT_WORDS, 0, multiple);
                }
                return compareSqrtBlocks(workspace);
            }
            if (oneBelow(workspace)) {
                // 商为 X-1 时，S=X-1 且 N-S²=S+U，可直接结束可能出现的相邻值循环。
                for (int i = 0; i < SQRT_WORDS; i++) {
                    if (workspace[i]-- != 0) {
                        break;
                    }
                }
                remainderWords(dividend, 8, normalization, workspace, SQRT_WORDS);
                addMultipleInPlace(workspace, SQRT_WORDS, 0, 1);
                return compareSqrtBlocks(workspace);
            }
            averageInPlace(workspace);
        }
    }

    /**
     * 输入为 127 或 128 位无符号数，返回其完整 64 位整数根。
     * 高半部整数根构造的上界误差不超过 2^32，一次 Newton 更新后候选最多高一，完整平方比较只需修正一次。
     */
    public static long sqrtUnsigned128(long low, long high) {
        long upper = sqrtUnsignedLong(high) + 1;
        long candidate;
        if (upper == DIGIT_BASE) {
            // 初值为 2^64，平均值仍小于 2^64，按最高位和其余位直接构造，避免初值回绕。
            candidate = Long.MIN_VALUE | (high >>> 1);
        } else {
            long quotientHigh = Long.divideUnsigned(high, upper);
            long remainder = high - quotientHigh * upper;
            long pair = (remainder << 32) | (low >>> 32);
            long quotient = (quotientHigh << 32) | Long.divideUnsigned(pair, upper);
            long initial = upper << 32;
            // 公共位与差异位分开求平均，不构造可能需要 65 位的和。
            candidate = (initial & quotient) + ((initial ^ quotient) >>> 1);
        }
        long squareLow = candidate * candidate, squareHigh = Math.unsignedMultiplyHigh(candidate, candidate);
        if (Long.compareUnsigned(squareHigh, high) > 0
                || (squareHigh == high && Long.compareUnsigned(squareLow, low) > 0)) {
            candidate--;
        }
        return candidate;
    }

    /**
     * seed 为 N 高 127 或 128 位整数根加一，零位模式表示 2^64，其余值按无符号 long 解释。
     * 幅值和 shift 遵守 sqrtScaled 的位宽约束；完整覆盖 workspace 后四组为商，返回 N>>>173 除以 seed 的无符号余数。
     */
    private static long divideSqrtSeed64(long w0, long w1, long w2, long w3, int shift, long seed, long[] workspace) {
        if ((seed & DIGIT_MASK) == 0) {
            // 低 32 位为零时，除数仍可写成单组种子左移 205 位；余数换回 173 位缩放。
            return divideSqrtSeed(w0, w1, w2, w3, shift, seed == 0 ? DIGIT_BASE : seed >>> 32, workspace) << 32;
        }
        long top = seed >>> 32, bottom = seed & DIGIT_MASK;
        int reducedShift = shift - 173;
        long remainder = scaledWord(w0, w1, w2, w3, 4, reducedShift);
        // 每组商都已校正到精确值，余数小于 2^64，保留乘减的低 64 位即可恢复全部余数。
        for (int i = SQRT_WORDS - 1; i >= 0; i--) {
            long current = scaledWord(w0, w1, w2, w3, i, reducedShift);
            long high = divideTwoDigitQuotient(remainder, current >>> 32, top, bottom);
            remainder = ((remainder << 32) | (current >>> 32)) - high * seed;
            long low = divideTwoDigitQuotient(remainder, current & DIGIT_MASK, top, bottom);
            remainder = ((remainder << 32) | (current & DIGIT_MASK)) - low * seed;
            workspace[SQRT_WORDS + i] = (high << 32) | low;
        }
        return remainder;
    }

    /**
     * 双组除数最高 bit 为一，remainder 按无符号 long 解释且小于除数，digit 为一个 32 位分组。
     * 返回 remainder 左移 32 位并补入 digit 后的单组商；低组比较覆盖完整除数，最多修正两次，无须回加。
     */
    private static long divideTwoDigitQuotient(long remainder, long digit, long top, long bottom) {
        long quotient, residual;
        if ((remainder >>> 32) == top) {
            quotient = DIGIT_MASK;
            residual = (remainder & DIGIT_MASK) + top;
        } else {
            quotient = Long.divideUnsigned(remainder, top);
            residual = remainder - quotient * top;
        }
        while (residual < DIGIT_BASE && Long.compareUnsigned(quotient * bottom, (residual << 32) | digit) > 0) {
            quotient--;
            residual += top;
        }
        return quotient;
    }

    /**
     * 幅值不超过 237 位且缩放结果 N 为 473 或 474 位，seed 为 N 高 63 或 64 位整数根加一。
     * 完整覆盖 workspace 后四组为商，返回 N>>>205 除以 seed 的余数；N 的低 205 位为零，原余数只需左移 205 位。
     */
    private static long divideSqrtSeed(long w0, long w1, long w2, long w3, int shift, long seed, long[] workspace) {
        if (seed == DIGIT_BASE) {
            // 该种子要求 N 为 474 位，故 shift 至少为 237，除以 2^237 的余数必为零。
            for (int i = 0; i < SQRT_WORDS; i++) {
                workspace[SQRT_WORDS + i] = scaledWord(w0, w1, w2, w3, i, shift - 237);
            }
            return 0;
        }
        int reducedShift = shift - 205;
        long remainder = scaledWord(w0, w1, w2, w3, 4, reducedShift);
        for (int i = SQRT_WORDS - 1; i >= 0; i--) {
            long current = scaledWord(w0, w1, w2, w3, i, reducedShift);
            long pair = (remainder << 32) | (current >>> 32);
            long high = Long.divideUnsigned(pair, seed);
            remainder = pair - high * seed;
            pair = (remainder << 32) | (current & DIGIT_MASK);
            long low = Long.divideUnsigned(pair, seed);
            remainder = pair - low * seed;
            workspace[SQRT_WORDS + i] = (high << 32) | low;
        }
        return remainder;
    }

    /** 两区间的精确和不超出四组容量，仅覆盖前四组估值，平均值向下取整。 */
    private static void averageInPlace(long[] workspace) {
        addMultipleInPlace(workspace, 0, SQRT_WORDS, 1);
        for (int i = 0; i < SQRT_WORDS - 1; i++) {
            workspace[i] = (workspace[i] >>> 1) | (workspace[i + 1] << 63);
        }
        workspace[SQRT_WORDS - 1] >>>= 1;
    }

    /** 输入按无符号位模式解释，返回不大于精确平方根的最大整数；余数与试减值最多 34 位，均装得进 long。 */
    public static long sqrtUnsignedLong(long value) {
        long root = 0, remainder = 0;
        for (int pair = (63 - Long.numberOfLeadingZeros(value)) >> 1; pair >= 0; pair--) {
            remainder = (remainder << 2) | ((value >>> (pair * 2)) & 3);
            long trial = (root << 2) | 1;
            root <<= 1;
            if (remainder >= trial) {
                remainder -= trial;
                root |= 1;
            }
        }
        return root;
    }

    /** 不物化被开方数；shift 为正时左移，为负时右移，幅值范围外补零。 */
    private static long scaledWord(long w0, long w1, long w2, long w3, int index, int shift) {
        int group = index - (shift >> 6), bits = shift & 63;
        long low = fourWord(w0, w1, w2, w3, group) << bits;
        return bits == 0 ? low : low | (fourWord(w0, w1, w2, w3, group - 1) >>> (64 - bits));
    }

    private static long fourWord(long w0, long w1, long w2, long w3, int index) {
        return switch (index) {
            case 0 -> w0;
            case 1 -> w1;
            case 2 -> w2;
            case 3 -> w3;
            default -> 0;
        };
    }

    /** 比较两个独立的四组无符号区间，后四组在迭代期间是商，结束后是余数。 */
    private static int compareSqrtBlocks(long[] workspace) {
        for (int i = SQRT_WORDS - 1; i >= 0; i--) {
            int comparison = Long.compareUnsigned(workspace[SQRT_WORDS + i], workspace[i]);
            if (comparison != 0) {
                return comparison;
            }
        }
        return 0;
    }

    /** 后四组商加一不会超出容量，检查其是否恰好等于前四组估值，不修改商。 */
    private static boolean oneBelow(long[] workspace) {
        long carry = 1;
        for (int i = 0; i < SQRT_WORDS; i++) {
            long next = workspace[SQRT_WORDS + i] + carry;
            if (next != workspace[i]) {
                return false;
            }
            carry = carry != 0 && next == 0 ? 1 : 0;
        }
        return true;
    }

    /** 两个四组区间互不重叠，目标容量足以容纳精确和；multiple 只能为一或二，源区间只读。 */
    private static void addMultipleInPlace(long[] workspace, int targetOffset, int valueOffset, int multiple) {
        int shift = multiple - 1;
        long carry = 0, shiftedCarry = 0;
        for (int i = 0; i < SQRT_WORDS; i++) {
            long current = workspace[valueOffset + i], addend = (current << shift) | shiftedCarry;
            shiftedCarry = shift == 0 ? 0 : current >>> 63;
            long sum = workspace[targetOffset + i] + addend;
            long next = sum + carry;
            carry = Long.compareUnsigned(sum, workspace[targetOffset + i]) < 0 || Long.compareUnsigned(next, sum) < 0 ? 1 : 0;
            workspace[targetOffset + i] = next;
        }
    }

    /** 模重复平方只保留余数，避免为大指数构造完整的二次幂。 */
    public static long[] powerOfTwoMod(long exponent, long[] modulus) {
        long[] result = remainder(new long[] {1}, modulus);
        if (result.length == 0 || exponent == 0) {
            return result;
        }
        long[] factor = remainder(new long[] {2}, modulus);
        while (exponent != 0) {
            if ((exponent & 1) != 0) {
                result = remainder(multiply(result, factor), modulus);
            }
            exponent >>>= 1;
            if (exponent != 0) {
                factor = remainder(multiply(factor, factor), modulus);
            }
        }
        return result;
    }
}
