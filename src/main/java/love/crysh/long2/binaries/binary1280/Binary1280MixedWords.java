package love.crysh.long2.binaries.binary1280;

import static love.crysh.long2.binaries.binary1280.Binary1280Encoding.WORDS;

final class Binary1280MixedWords {
    private Binary1280MixedWords() {
    }

    static int highestDifferent(Binary1280 a, long atop, MutableBinary1280 b, long btop) {
        if (atop != btop) {
            return WORDS - 1;
        }
        for (int group = 1; group < WORDS; group++) {
            if (a.getRawLong(group) != b.getRawLong(group)) {
                return WORDS - 1 - group;
            }
        }
        return -1;
    }

    /** Writes the requested low columns, shifting at most one input by 1 to 63 bits. */
    static void combine(long[] out, int count, Binary1280 a, long atop, MutableBinary1280 b, long btop,
            int aShift, int bShift, boolean adding, boolean aLarger) {
        long aPrevious = 0, bPrevious = 0, carry = 0;
        int end = Math.min(count, WORDS);
        for (int i = 0; i < end; i++) {
            long aw = i == WORDS - 1 ? atop : a.getRawLong(WORDS - 1 - i);
            long bw = i == WORDS - 1 ? btop : b.getRawLong(WORDS - 1 - i);
            long x = (aw << aShift) | aPrevious, y = (bw << bShift) | bPrevious;
            aPrevious = aShift == 0 ? 0 : aw >>> (Long.SIZE - aShift);
            bPrevious = bShift == 0 ? 0 : bw >>> (Long.SIZE - bShift);
            if (adding) {
                long sum = x + y, next = sum + carry;
                out[i] = next;
                carry = Long.compareUnsigned(sum, x) < 0 || Long.compareUnsigned(next, sum) < 0 ? 1 : 0;
            } else {
                long high = aLarger ? x : y, low = aLarger ? y : x;
                long difference = high - low;
                out[i] = difference - carry;
                carry = Long.compareUnsigned(high, low) < 0 || Long.compareUnsigned(difference, carry) < 0 ? 1 : 0;
            }
        }
        if (count > WORDS) {
            out[WORDS] = adding ? aPrevious + bPrevious + carry
                    : (aLarger ? aPrevious - bPrevious : bPrevious - aPrevious) - carry;
        }
    }
}
