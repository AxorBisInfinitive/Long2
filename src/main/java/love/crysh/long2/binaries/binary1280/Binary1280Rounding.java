package love.crysh.long2.binaries.binary1280;

import java.util.Arrays;

import love.crysh.long2.binaries.internal.UnsignedWords;

import static love.crysh.long2.binaries.binary1280.Binary1280Encoding.*;

/** 将低组在前的整数幅值按最近偶数规则舍入并编码为 Binary1280。 */
final class Binary1280Rounding {
    private Binary1280Rounding() {
    }

    /** 将一个源分组按位偏移并入独占窗口，窗口外的位丢弃。 */
    static void insert(long[] target, long word, long offset) {
        if (offset < 0) {
            if (offset > -64) {
                target[0] |= word >>> (int) -offset;
            }
            return;
        }
        long group = offset / 64;
        int bits = (int) (offset & 63);
        if (group < target.length) {
            target[(int) group] |= word << bits;
        }
        if (bits != 0 && group + 1 < target.length) {
            target[(int) group + 1] |= word >>> (64 - bits);
        }
    }

    /** distance 为正时右移，为负时左移，范围外的源分组补零。 */
    static long shiftedWord(long[] magnitude, int index, int distance) {
        int group = index + (distance >> 6), bits = distance & 63;
        long low = group < 0 ? 0 : UnsignedWords.word(magnitude, group);
        if (bits == 0) {
            return low;
        }
        long high = group < -1 ? 0 : UnsignedWords.word(magnitude, group + 1);
        return (low >>> bits) | (high << (64 - bits));
    }

    static Binary1280 roundDyadic(boolean negative, long[] magnitude, long scale) {
        return roundDyadic(negative, magnitude, scale, 0);
    }

    /** tailDirection 只在精确中点决定幅值增减。调用方保证尾项无法跨过非中点与舍入边界之间的距离。 */
    static Binary1280 roundDyadic(boolean negative, long[] magnitude, long scale, int tailDirection) {
        int length = UnsignedWords.bitLength(magnitude);
        if (length == 0) {
            return zero(negative);
        }
        long exponent = scale + length - 1;
        if (exponent > Binary1280.FORMAT.maxExponent()) {
            return infinity(negative);
        }
        if (exponent < QMIN - 1L) {
            return zero(negative);
        }
        long quantum = Math.max(exponent - FRACTION_BITS, QMIN);
        int discarded = Math.toIntExact(quantum - scale);
        long[] kept = new long[WORDS];
        for (int i = 0; i < kept.length; i++) {
            kept[i] = shiftedWord(magnitude, i, discarded);
        }
        boolean increment = discarded > 0 && UnsignedWords.bit(magnitude, discarded - 1)
                && (UnsignedWords.anyLow(magnitude, discarded - 1)
                        || (tailDirection == 0 ? (kept[0] & 1) != 0 : tailDirection > 0));
        return packRounded(negative, kept, quantum, increment);
    }

    static Binary1280 roundRational(boolean negative, long[] numerator, long[] denominator, long scale) {
        if (UnsignedWords.bitLength(numerator) == 0) {
            return zero(negative);
        }
        int ratioExponent = UnsignedWords.bitLength(numerator) - UnsignedWords.bitLength(denominator);
        int comparison = ratioExponent >= 0
                ? UnsignedWords.compareShifted(numerator, denominator, ratioExponent)
                : -UnsignedWords.compareShifted(denominator, numerator, -ratioExponent);
        long exponent = scale + ratioExponent - (comparison < 0 ? 1 : 0);
        if (exponent > Binary1280.FORMAT.maxExponent()) {
            return infinity(negative);
        }
        if (exponent < QMIN - 1L) {
            return zero(negative);
        }
        long quantum = Math.max(exponent - FRACTION_BITS, QMIN);
        long shift = scale - quantum;
        UnsignedWords.Division division;
        if (shift >= 0) {
            division = UnsignedWords.divideShifted(numerator, Math.toIntExact(shift), denominator);
        } else {
            denominator = UnsignedWords.left(denominator, Math.toIntExact(-shift));
            division = UnsignedWords.divide(numerator, denominator);
        }
        int half = -UnsignedWords.compareShifted(denominator, division.remainder(), 1);
        long[] quotient = division.quotient();
        return packRounded(negative, quotient.length == WORDS ? quotient : Arrays.copyOf(quotient, WORDS), quantum,
                half > 0 || half == 0 && UnsignedWords.bit(quotient, 0));
    }

    /** kept 独占且恰好二十组，有效数字至多 1252 位。舍入与归一化在最终位权完成。 */
    static Binary1280 packRounded(boolean negative, long[] kept, long quantum, boolean increment) {
        if (increment) {
            for (int i = 0; i < kept.length; i++) {
                if (++kept[i] != 0) {
                    break;
                }
            }
        }
        if ((kept[WORDS - 1] & (HIDDEN_BIT << 1)) != 0) {
            for (int i = 0; i < WORDS - 1; i++) {
                kept[i] = (kept[i] >>> 1) | (kept[i + 1] << 63);
            }
            kept[WORDS - 1] >>>= 1;
            quantum++;
        }
        int length = UnsignedWords.bitLength(kept);
        if (length == 0) {
            return zero(negative);
        }
        long exponent = quantum + length - 1;
        if (exponent > Binary1280.FORMAT.maxExponent()) {
            return infinity(negative);
        }
        long encoded = exponent < Binary1280.FORMAT.minExponent() ? 0 : exponent + BIAS;
        kept[WORDS - 1] = (negative ? Long.MIN_VALUE : 0) | (encoded << TOP_FRACTION_BITS) | (kept[WORDS - 1] & FRACTION_MASK);
        return raw(kept);
    }

    /** Decimal endpoint rounding can write the encoding without constructing a floating value. */
    static void roundDyadicInto(long[] magnitude, long scale, long[] out) {
        roundDyadicInto(false, magnitude, 0, magnitude.length, scale, 0, out, 0);
    }

    /**
     * Rounds into twenty words and returns the encoding kind. The ranges must be disjoint
     * or start at exactly the same position.
     * Kind is zero, {@code EXPONENT_MASK} for infinity, or one for finite nonzero.
     * A nonzero tail direction changes only an exact midpoint; the caller rules out any other crossing.
     */
    static int roundDyadicInto(boolean negative, long[] words, int source, int sourceLength,
            long scale, int tailDirection, long[] out, int destination) {
        int length = bitLength(words, source, sourceLength);
        if (length == 0) {
            writeSpecial(out, destination, negative, 0);
            return 0;
        }
        long exponent = scale + length - 1L;
        if (exponent > EMAX) {
            writeSpecial(out, destination, negative, EXPONENT_MASK);
            return EXPONENT_MASK;
        }
        if (exponent < QMIN - 1L) {
            writeSpecial(out, destination, negative, 0);
            return 0;
        }
        long quantum = Math.max(exponent - FRACTION_BITS, QMIN);
        int discarded = Math.toIntExact(quantum - scale);
        boolean increment = discarded > 0 && bit(words, source, sourceLength, discarded - 1)
                && (anyLow(words, source, sourceLength, discarded - 1)
                        || (tailDirection == 0 ? bit(words, source, sourceLength, discarded) : tailDirection > 0));
        if (discarded < 0) {
            for (int i = WORDS - 1; i >= 0; i--) {
                out[destination + i] = shiftedWord(words, source, sourceLength, i, discarded);
            }
        } else {
            for (int i = 0; i < WORDS; i++) {
                out[destination + i] = shiftedWord(words, source, sourceLength, i, discarded);
            }
        }
        return packRoundedInto(negative, out, destination, quantum, increment);
    }

    private static int bitLength(long[] words, int offset, int length) {
        while (length > 0 && words[offset + length - 1] == 0) {
            length--;
        }
        return length == 0 ? 0
                : (length - 1) * Long.SIZE + Long.SIZE
                        - Long.numberOfLeadingZeros(words[offset + length - 1]);
    }

    private static long shiftedWord(long[] words, int offset, int length, int index, int distance) {
        int group = index + (distance >> 6), bits = distance & 63;
        long low = group < 0 || group >= length ? 0 : words[offset + group];
        if (bits == 0) {
            return low;
        }
        long high = group + 1 < 0 || group + 1 >= length ? 0 : words[offset + group + 1];
        return (low >>> bits) | (high << (Long.SIZE - bits));
    }

    private static boolean bit(long[] words, int offset, int length, int index) {
        return index >= 0 && (index >>> 6) < length
                && (words[offset + (index >>> 6)] & (1L << index)) != 0;
    }

    private static boolean anyLow(long[] words, int offset, int length, int count) {
        if (count <= 0) {
            return false;
        }
        int whole = Math.min(count >>> 6, length);
        for (int i = 0; i < whole; i++) {
            if (words[offset + i] != 0) {
                return true;
            }
        }
        int bits = count & 63;
        return whole < length && bits != 0
                && (words[offset + whole] & ((1L << bits) - 1)) != 0;
    }

    /** Replaces twenty kept words with the raw encoding and reports zero, infinity, or finite nonzero. */
    static int packRoundedInto(boolean negative, long[] kept, int offset, long quantum, boolean increment) {
        int top = offset + WORDS - 1;
        if (increment) {
            for (int i = offset; i <= top; i++) {
                if (++kept[i] != 0) {
                    break;
                }
            }
        }
        if ((kept[top] & (HIDDEN_BIT << 1)) != 0) {
            for (int i = offset; i < top; i++) {
                kept[i] = (kept[i] >>> 1) | (kept[i + 1] << 63);
            }
            kept[top] >>>= 1;
            quantum++;
        }
        int high = top;
        while (high >= offset && kept[high] == 0) {
            high--;
        }
        if (high < offset) {
            writeSpecial(kept, offset, negative, 0);
            return 0;
        }
        long exponent = quantum + (high - offset) * 64L + 63 - Long.numberOfLeadingZeros(kept[high]);
        if (exponent > EMAX) {
            writeSpecial(kept, offset, negative, EXPONENT_MASK);
            return EXPONENT_MASK;
        }
        long encoded = exponent < EMIN ? 0 : exponent + BIAS;
        kept[top] = (negative ? Long.MIN_VALUE : 0) | (encoded << TOP_FRACTION_BITS) | (kept[top] & FRACTION_MASK);
        return 1;
    }

    static void writeSpecial(long[] out, int offset, boolean negative, int exponent) {
        Arrays.fill(out, offset, offset + WORDS - 1, 0);
        out[offset + WORDS - 1] = (negative ? Long.MIN_VALUE : 0) | ((long) exponent << TOP_FRACTION_BITS);
    }

}
