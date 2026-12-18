package love.crysh.long2.binaries.binary1280;

import love.crysh.long2.util.interfaces.Binary;

final class Binary1280Encoding {
    static final int WORDS = 20;
    static final int PRECISION = 1252;
    static final int FRACTION_BITS = PRECISION - 1;
    static final int TOP_FRACTION_BITS = 35;
    static final int EXPONENT_MASK = 0x0fff_ffff;
    static final int BIAS = 134217727;
    static final int EMIN = 1 - BIAS;
    static final int EMAX = BIAS;
    static final int QMIN = EMIN - FRACTION_BITS;
    static final long HIDDEN_BIT = 1L << TOP_FRACTION_BITS;
    static final long FRACTION_MASK = HIDDEN_BIT - 1;

    private Binary1280Encoding() {
    }

    static boolean isNative(Binary<?> value) {
        return value instanceof Binary1280 || value instanceof MutableBinary1280;
    }

    /** Only called after an entry point verifies both supported concrete types. */
    static long[] nativeMagnitude(Binary<?> value) {
        return value instanceof Binary1280 immutable ? magnitude(immutable) : magnitude((MutableBinary1280) value);
    }

    static long[] magnitude(Binary1280 value) {
        long[] words = new long[WORDS];
        words[WORDS - 1] = value.getSignificandLong(0);
        for (int i = 0; i < WORDS - 1; i++) {
            words[i] = value.getRawLong(WORDS - 1 - i);
        }
        return words;
    }

    static long[] magnitude(MutableBinary1280 value) {
        long[] words = new long[WORDS];
        value.copyLowerWords(words, 0);
        words[WORDS - 1] = value.getSignificandLong(0);
        return words;
    }

    static int fractionBitLength(Binary1280 value, long top) {
        int group = 0;
        long word = top & FRACTION_MASK;
        while (word == 0 && group < WORDS - 1) {
            word = value.getRawLong(++group);
        }
        return (WORDS - group) * Long.SIZE - Long.numberOfLeadingZeros(word);
    }

    static int fractionBitLength(MutableBinary1280 value, long top) {
        int group = 0;
        long word = top & FRACTION_MASK;
        while (word == 0 && group < WORDS - 1) {
            word = value.getRawLong(++group);
        }
        return (WORDS - group) * Long.SIZE - Long.numberOfLeadingZeros(word);
    }

    static Binary1280 zero(boolean negative) {
        return negative ? Binary1280.NEGATIVE_ZERO : Binary1280.ZERO;
    }

    static Binary1280 infinity(boolean negative) {
        return negative ? Binary1280.NEGATIVE_INFINITY : Binary1280.POSITIVE_INFINITY;
    }

    static Binary1280 raw(long[] words) {
        return Binary1280.fromRawBits(words[19], words[18], words[17], words[16], words[15],
                words[14], words[13], words[12], words[11], words[10],
                words[9], words[8], words[7], words[6], words[5],
                words[4], words[3], words[2], words[1], words[0]);
    }
}
