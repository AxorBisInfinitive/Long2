package love.crysh.long2.binaries.internal;

import java.util.Objects;

import love.crysh.long2.util.interfaces.Binary;

/** Exact numeric comparison across Binary implementations and formats. */
public final class BinaryComparison {
    private BinaryComparison() {
    }

    public static Binary.Comparison compare(Binary<?> left, Binary<?> right) {
        Objects.requireNonNull(left);
        Objects.requireNonNull(right);
        if (left.isNaN() || right.isNaN()) {
            return Binary.Comparison.UNORDERED;
        }
        if (left.isZero() && right.isZero()) {
            return Binary.Comparison.EQUAL;
        }

        boolean negative = left.signBit();
        if (negative != right.signBit()) {
            return negative ? Binary.Comparison.LESS : Binary.Comparison.GREATER;
        }

        int magnitudeComparison = compareMagnitude(left, right);
        if (negative) {
            magnitudeComparison = -magnitudeComparison;
        }
        return magnitudeComparison < 0 ? Binary.Comparison.LESS
                : magnitudeComparison > 0 ? Binary.Comparison.GREATER
                : Binary.Comparison.EQUAL;
    }

    private static int compareMagnitude(Binary<?> left, Binary<?> right) {
        if (left.isInfinite()) {
            return right.isInfinite() ? 0 : 1;
        }
        if (right.isInfinite()) {
            return -1;
        }
        if (left.isZero()) {
            return right.isZero() ? 0 : -1;
        }
        if (right.isZero()) {
            return 1;
        }

        int leftGroups = groupCount(left);
        int rightGroups = groupCount(right);
        int leftFirst = firstNonzeroGroup(left, leftGroups);
        int rightFirst = firstNonzeroGroup(right, rightGroups);
        int leftShift = Long.numberOfLeadingZeros(left.getSignificandLong(leftFirst));
        int rightShift = Long.numberOfLeadingZeros(right.getSignificandLong(rightFirst));
        long leftLength = bitLength(left, leftGroups, leftFirst);
        long rightLength = bitLength(right, rightGroups, rightFirst);
        long leftExponent = left.scaleExponent() + leftLength - 1L;
        long rightExponent = right.scaleExponent() + rightLength - 1L;
        int exponentComparison = Long.compare(leftExponent, rightExponent);
        if (exponentComparison != 0) {
            return exponentComparison;
        }

        int chunks = Math.max(leftGroups - leftFirst, rightGroups - rightFirst);
        for (int i = 0; i < chunks; i++) {
            long leftWord = normalizedGroup(left, leftGroups, leftFirst, leftShift, i);
            long rightWord = normalizedGroup(right, rightGroups, rightFirst, rightShift, i);
            int comparison = Long.compareUnsigned(leftWord, rightWord);
            if (comparison != 0) {
                return comparison;
            }
        }
        return 0;
    }

    private static int groupCount(Binary<?> value) {
        return (int) ((value.format().precision() + 63L) / 64);
    }

    private static int firstNonzeroGroup(Binary<?> value, int groups) {
        int index = 0;
        while (index < groups && value.getSignificandLong(index) == 0) {
            index++;
        }
        return index;
    }

    private static long bitLength(Binary<?> value, int groups, int first) {
        long leading = value.getSignificandLong(first);
        return (groups - first - 1L) * Long.SIZE + Long.SIZE - Long.numberOfLeadingZeros(leading);
    }

    private static long normalizedGroup(
            Binary<?> value, int groups, int first, int shift, int chunk) {
        int index = first + chunk;
        if (index >= groups) {
            return 0;
        }
        long word = value.getSignificandLong(index);
        if (shift == 0) {
            return word;
        }
        long next = index + 1 < groups ? value.getSignificandLong(index + 1) : 0;
        return (word << shift) | (next >>> (Long.SIZE - shift));
    }
}
