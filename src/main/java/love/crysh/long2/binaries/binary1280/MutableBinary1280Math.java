package love.crysh.long2.binaries.binary1280;

import java.util.Arrays;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.Integral;

import static love.crysh.long2.binaries.binary1280.Binary1280Encoding.*;

/** Converts primitive and external values into the mutable format. */
final class MutableBinary1280Math {
    private static final int A = 0, OUT = WORDS, BASIC = 2 * WORDS;

    private MutableBinary1280Math() {
    }

    static MutableBinary1280 setLong(MutableBinary1280 target, long value) {
        boolean negative = value < 0;
        return setExactWord(target, negative, negative ? -value : value, 0);
    }

    static MutableBinary1280 setFloat(MutableBinary1280 target, float value) {
        int bits = Float.floatToRawIntBits(value);
        boolean negative = bits < 0;
        int encoded = (bits >>> 23) & 0xff;
        long fraction = bits & 0x7fffffL;
        if (encoded == 0xff) {
            return fraction == 0 ? target.setSpecial(negative, EXPONENT_MASK, false) : target.setCanonicalNaN();
        }
        long scale = (encoded == 0 ? 1L : encoded) - 127 - 23;
        return setExactWord(target, negative, encoded == 0 ? fraction : fraction | (1L << 23), scale);
    }

    static MutableBinary1280 setDouble(MutableBinary1280 target, double value) {
        long bits = Double.doubleToRawLongBits(value);
        boolean negative = bits < 0;
        int encoded = (int) ((bits >>> 52) & 0x7ff);
        long fraction = bits & 0x000f_ffff_ffff_ffffL;
        if (encoded == 0x7ff) {
            return fraction == 0 ? target.setSpecial(negative, EXPONENT_MASK, false) : target.setCanonicalNaN();
        }
        long scale = (encoded == 0 ? 1L : encoded) - 1023 - 52;
        return setExactWord(target, negative, encoded == 0 ? fraction : fraction | (1L << 52), scale);
    }

    private static MutableBinary1280 setExactWord(MutableBinary1280 target, boolean negative,
            long magnitude, long scale) {
        if (magnitude == 0) {
            return target.setSpecial(negative, 0, false);
        }
        int length = Long.SIZE - Long.numberOfLeadingZeros(magnitude);
        long exponent = scale + length - 1;
        if (exponent >= EMIN) {
            int shift = TOP_FRACTION_BITS + 1 - length;
            long top = shift >= 0 ? magnitude << shift : magnitude >>> -shift;
            long next = shift >= 0 ? 0 : magnitude << (64 + shift);
            return target.setRawWords((negative ? Long.MIN_VALUE : 0)
                    | ((exponent + BIAS) << TOP_FRACTION_BITS) | (top & FRACTION_MASK),
                    next, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        long[] w = target.workspace(BASIC);
        w[A] = magnitude;
        return roundDyadic(target, w, A, 1, scale, negative);
    }

    static MutableBinary1280 setFromInt(MutableBinary1280 target, Integral<?> value) {
        long[] w = target.workspace(BASIC);
        clear(w, A, 20);
        boolean negative = value.isNegative();
        int bits = value.bitLength();
        if (bits > EMAX + 1L) {
            return target.setSpecial(negative, EXPONENT_MASK, false);
        }
        int sourceGroups = value.format().bitWidth() / 64;
        int needed = (int) ((bits + 64L) / 64);
        long dropped = Math.max(bits + 1L - (PRECISION + 3), 0);
        long carry = negative ? 1 : 0;
        boolean sticky = false;
        for (int group = 0; group < needed; group++) {
            long raw = value.getLong(sourceGroups - 1 - group);
            long magnitude = negative ? ~raw + carry : raw;
            if (negative) {
                carry = carry != 0 && magnitude == 0 ? 1 : 0;
            }
            long position = group * 64L - dropped;
            if (position <= -64) {
                sticky |= magnitude != 0;
                continue;
            }
            if (position < 0) {
                int lost = (int) -position;
                sticky |= (magnitude & ((1L << lost) - 1)) != 0;
                magnitude >>>= lost;
                position = 0;
            }
            insert(w, A, magnitude, position, 20);
        }
        if (sticky) {
            w[A] |= 1;
        }
        return roundDyadic(target, w, A, 20, dropped, negative);
    }

    static MutableBinary1280 setFromBinary(MutableBinary1280 target, Binary<?> value) {
        if (value.isNaN()) {
            return target.setCanonicalNaN();
        }
        boolean negative = value.signBit();
        if (value.isInfinite()) {
            return target.setSpecial(negative, EXPONENT_MASK, false);
        }
        if (value.isZero()) {
            return target.setSpecial(negative, 0, false);
        }
        int precision = value.format().precision();
        long scale = value.scaleExponent();
        long maximumExponent = scale + precision - 1L;
        if (maximumExponent < QMIN - 1L) {
            return target.setSpecial(negative, 0, false);
        }
        if (maximumExponent > EMAX) {
            return target.setSpecial(negative, EXPONENT_MASK, false);
        }
        int groups = (int) ((precision + 63L) >>> 6);
        long guard = QMIN - 1L - scale;
        int lastLeading = guard > 0 ? groups - 1 - (int) (guard / 64) : groups - 1;
        int first = 0;
        long top;
        do {
            top = value.getSignificandLong(first++);
            if (top == 0 && first > lastLeading) {
                return target.setSpecial(negative, 0, false);
            }
        } while (top == 0 && first < groups);
        long length = (groups - (long) first + 1) * 64L - Long.numberOfLeadingZeros(top);
        long exponent = scale + length - 1;
        if (exponent < QMIN - 1L) {
            return target.setSpecial(negative, 0, false);
        }
        long dropped = Math.max(length - (PRECISION + 2L), 0);
        long[] w = target.workspace(BASIC);
        clear(w, A, 20);
        int last = groups - 1 - (int) (dropped / 64);
        long word = top;
        for (int group = first - 1; group <= last; group++) {
            word = group == first - 1 ? top : value.getSignificandLong(group);
            long position = (groups - 1L - group) * 64 - dropped;
            if (position < 0) {
                w[A] |= word >>> (int) -position;
            } else {
                insert(w, A, word, position, 20);
            }
        }
        int discarded = (int) (Math.max(exponent - FRACTION_BITS, QMIN) - scale - dropped);
        if (dropped != 0 && bit(w, A, 20, discarded - 1)
                && !bit(w, A, 20, discarded) && !anyLow(w, A, 20, discarded - 1)) {
            int partial = (int) (dropped & 63);
            boolean sticky = partial != 0 && (word & ((1L << partial) - 1)) != 0;
            for (int i = groups - 1; i > last && !sticky; i--) {
                sticky = value.getSignificandLong(i) != 0;
            }
            if (sticky) {
                w[A] |= 1;
            }
        }
        return roundDyadic(target, w, A, 20, scale + dropped, negative);
    }

    private static MutableBinary1280 roundDyadic(
            MutableBinary1280 target, long[] w, int source, int sourceLength, long scale, boolean negative) {
        Binary1280Rounding.roundDyadicInto(
                negative, w, source, sourceLength, scale, 0, w, OUT);
        target.writeWords(w, OUT);
        return target;
    }

    private static boolean bit(long[] w, int offset, int length, int index) {
        return index >= 0 && (index >>> 6) < length
                && (w[offset + (index >>> 6)] & (1L << index)) != 0;
    }

    private static boolean anyLow(long[] w, int offset, int length, int count) {
        if (count <= 0) {
            return false;
        }
        int whole = Math.min(count >>> 6, length);
        for (int i = 0; i < whole; i++) {
            if (w[offset + i] != 0) {
                return true;
            }
        }
        int bits = count & 63;
        return whole < length && bits != 0
                && (w[offset + whole] & ((1L << bits) - 1)) != 0;
    }

    private static void clear(long[] words, int offset, int length) {
        Arrays.fill(words, offset, offset + length, 0);
    }

    private static void insert(long[] w, int target, long word, long position, int length) {
        if (position < 0) {
            return;
        }
        int group = (int) (position >>> 6);
        int bits = (int) position & 63;
        if (group < length) {
            w[target + group] |= word << bits;
        }
        if (bits != 0 && group + 1 < length) {
            w[target + group + 1] |= word >>> (64 - bits);
        }
    }

}
