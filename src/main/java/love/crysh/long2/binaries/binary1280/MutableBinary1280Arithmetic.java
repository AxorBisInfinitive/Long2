package love.crysh.long2.binaries.binary1280;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.binaries.internal.UnsignedWords;

import static love.crysh.long2.binaries.binary1280.Binary1280Encoding.*;
import static love.crysh.long2.binaries.binary1280.Binary1280Rounding.packRoundedInto;
import static love.crysh.long2.binaries.binary1280.Binary1280Rounding.roundDyadicInto;

final class MutableBinary1280Arithmetic {
    private static final int LEFT = 0, RIGHT = WORDS, RESULT = 2 * WORDS;
    private static final int PRODUCT = RESULT;
    private static final int DIVIDEND = 3 * WORDS, DIVISOR = DIVIDEND + 42;
    private static final int MOD_FACTOR = DIVISOR + WORDS, MOD_PRODUCT = MOD_FACTOR + WORDS;
    private static final int MOD_DOUBLE = MOD_PRODUCT + 2 * WORDS;
    private static final int FINITE_NONZERO = 0, ZERO_VALUE = 1, INFINITY_VALUE = 2, NAN_VALUE = 3;

    private MutableBinary1280Arithmetic() {
    }

    static MutableBinary1280 add(MutableBinary1280 a, MutableBinary1280 b, boolean subtract) {
        MutableBinary1280 result = MutableBinary1280.empty();
        addKernel(result, a, b, subtract);
        return result.finishTemporary();
    }

    static MutableBinary1280 addAssign(
            MutableBinary1280 target, MutableBinary1280 other, boolean subtract) {
        addKernel(target, target, other, subtract);
        return target;
    }

    static MutableBinary1280 add(MutableBinary1280 a, Binary1280 b, boolean subtract) {
        return addMixed(MutableBinary1280.empty(), a, b, subtract).finishTemporary();
    }

    static MutableBinary1280 addAssign(MutableBinary1280 target, Binary1280 b, boolean subtract) {
        return addMixed(target, target, b, subtract);
    }

    private static MutableBinary1280 addMixed(MutableBinary1280 target, MutableBinary1280 a, Binary1280 b,
            boolean subtract) {
        long ar = a.getRawLong(0), br = b.getRawLong(0);
        int ac = encodedExponent(ar), bc = encodedExponent(br);
        int ak = classify(a, ar, ac), bk = classify(b, br, bc);
        boolean an = ar < 0, bn = (br < 0) ^ subtract;
        long bResultTop = br ^ (subtract ? Long.MIN_VALUE : 0);
        if (ak == NAN_VALUE || bk == NAN_VALUE) {
            return target.setCanonicalNaN();
        }
        if (ak == INFINITY_VALUE || bk == INFINITY_VALUE) {
            return ak == INFINITY_VALUE && bk == INFINITY_VALUE && an != bn
                    ? target.setCanonicalNaN() : special(target, ak == INFINITY_VALUE ? an : bn, EXPONENT_MASK, false);
        }
        if (ak == ZERO_VALUE) {
            return bk == ZERO_VALUE ? special(target, an && bn, 0, false) : target.writeFrom(b, bResultTop);
        }
        if (bk == ZERO_VALUE) {
            return finishTop(target, a, ar, ar);
        }
        int gap = ac - bc;
        if (gap >= PRECISION + 2) {
            return finishTop(target, a, ar, ar);
        }
        if (gap <= -(PRECISION + 2)) {
            return target.writeFrom(b, bResultTop);
        }
        long atop = (ar & FRACTION_MASK) | (ac == 0 ? 0 : HIDDEN_BIT);
        long btop = (br & FRACTION_MASK) | (bc == 0 ? 0 : HIDDEN_BIT);
        boolean adding = an == bn;
        if (ac == bc || (ac | bc) == 1) {
            return addEqualMixed(target, a, b, atop, btop, an, bn, ac, bc);
        }
        if (ac != 0 && bc != 0) {
            int distance = Math.abs(gap);
            boolean aHigh = gap > 0;
            if (distance == PRECISION + 1) {
                if (!adding && (aHigh ? a.emptyFraction() && !b.emptyFraction()
                        : b.emptyFraction() && !a.emptyFraction())) {
                    return belowNormalPowerOfTwo(target, Math.max(ac, bc), aHigh ? an : bn);
                }
                return aHigh ? finishTop(target, a, ar, ar) : target.writeFrom(b, bResultTop);
            }
            if (distance < Long.SIZE) {
                int count = (PRECISION + distance + (adding ? 1 : 0) + Long.SIZE - 1) / Long.SIZE;
                long[] work = workspace(target, count);
                Binary1280MixedWords.combine(work, count, b, btop, a, atop,
                        Math.max(-gap, 0), Math.max(gap, 0), adding, !aHigh);
                roundDyadicInto(aHigh ? an : bn, work, 0, count, scaleExponent(Math.min(ac, bc)), 0, work, 0);
                return finishWords(target, work, 0);
            }
        }
        long aq = scaleExponent(ac), bq = scaleExponent(bc);
        int al = ac == 0 ? fractionBitLength(a, ar) : PRECISION;
        int bl = bc == 0 ? Binary1280Encoding.fractionBitLength(b, br) : PRECISION;
        long ae = aq + al - 1L, be = bq + bl - 1L;
        if (ae - be >= PRECISION + 2L) {
            return finishTop(target, a, ar, ar);
        }
        if (be - ae >= PRECISION + 2L) {
            return target.writeFrom(b, bResultTop);
        }
        int span = alignedSpan(ae, be, aq, bq, adding);
        long[] work = workspace(target, RESULT + Math.max(WORDS, span));
        readMagnitude(a, work, LEFT);
        readMagnitude(b, work, RIGHT);
        return finishAlignedSum(target, work, al, aq, ae, an, bl, bq, be, bn, span);
    }

    private static MutableBinary1280 addEqualMixed(MutableBinary1280 target, MutableBinary1280 a, Binary1280 b,
            long atop, long btop, boolean an, boolean bn, int ac, int bc) {
        int encoded = Math.max(ac, bc);
        if (an == bn) {
            if (encoded == EXPONENT_MASK - 1) {
                return special(target, an, EXPONENT_MASK, false);
            }
            long[] work = workspace(target, WORDS);
            Binary1280MixedWords.combine(work, WORDS, b, btop, a, atop, 0, 0, true, true);
            if (ac == bc && ac != 0 || (work[WORDS - 1] & (HIDDEN_BIT << 1)) != 0) {
                return encodeCarriedSum(target, work, an, encoded + 1);
            }
            work[WORDS - 1] |= an ? Long.MIN_VALUE : 0;
            return finishWords(target, work, 0);
        }
        int highest = Binary1280MixedWords.highestDifferent(b, btop, a, atop);
        if (highest < 0) {
            return special(target, false, 0, false);
        }
        long aw = finiteWord(a, atop, highest);
        long bw = highest == WORDS - 1 ? btop : b.getRawLong(WORDS - 1 - highest);
        boolean aLarger = Long.compareUnsigned(aw, bw) > 0, negative = aLarger ? an : bn;
        if (highest == 0) {
            return encodeExactWord(target, negative, aLarger ? aw - bw : bw - aw, scaleExponent(encoded));
        }
        long[] work = workspace(target, WORDS);
        Binary1280MixedWords.combine(work, highest + 1, b, btop, a, atop, 0, 0, false, !aLarger);
        clear(work, highest + 1, WORDS - highest - 1);
        return encodeDifference(target, work, negative, encoded);
    }

    private static MutableBinary1280 addKernel(MutableBinary1280 target, MutableBinary1280 a, MutableBinary1280 b, boolean subtract) {
        long ar = rawWord(a, 0), br = rawWord(b, 0);
        int ac = (int) ((ar >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int bc = (int) ((br >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int ak = classify(a, ar, ac), bk = classify(b, br, bc);
        if (ak == NAN_VALUE || bk == NAN_VALUE) {
            return special(target, false, EXPONENT_MASK, true);
        }
        boolean aNegative = ar < 0, bNegative = (br < 0) ^ subtract;
        boolean aInfinite = ak == INFINITY_VALUE, bInfinite = bk == INFINITY_VALUE;
        if (aInfinite || bInfinite) {
            if (aInfinite && bInfinite && aNegative != bNegative) {
                return special(target, false, EXPONENT_MASK, true);
            }
            return aInfinite ? finishOperand(target, a, aNegative)
                    : special(target, bNegative, EXPONENT_MASK, false);
        }
        boolean aZero = ak == ZERO_VALUE, bZero = bk == ZERO_VALUE;
        if (aZero || bZero) {
            if (aZero && bZero) {
                return special(target, aNegative && bNegative, 0, false);
            }
            return aZero ? finishOperand(target, b, bNegative) : finishOperand(target, a, aNegative);
        }

        int gap = ac - bc;
        if (gap >= PRECISION + 2) {
            return finishOperand(target, a, aNegative);
        }
        if (gap <= -(PRECISION + 2)) {
            return finishOperand(target, b, bNegative);
        }
        if (ac == bc) {
            return addSameExponent(target, a, b, aNegative, bNegative, ar, br, ac);
        }
        if ((ac | bc) == 1) {
            return ac == 1
                    ? addAtMinimumScale(target, a, b, aNegative, bNegative, ar, br)
                    : addAtMinimumScale(target, b, a, bNegative, aNegative, br, ar);
        }
        if (ac != 0 && bc != 0) {
            if (gap == PRECISION + 1) {
                return addAtFarBoundary(target, a, ar, ac, b, aNegative, bNegative);
            }
            if (gap == -(PRECISION + 1)) {
                return addAtFarBoundary(target, b, br, bc, a, bNegative, aNegative);
            }
            if (gap > 0 && gap < Long.SIZE) {
                return addNearNormal(target, a, aNegative, b, bc, bNegative, gap);
            }
            if (gap < 0 && gap > -Long.SIZE) {
                return addNearNormal(target, b, bNegative, a, ac, aNegative, -gap);
            }
        }

        long aq = scaleExponent(ac), bq = scaleExponent(bc);
        int al = ac == 0 ? fractionBitLength(a, ar) : PRECISION;
        int bl = bc == 0 ? fractionBitLength(b, br) : PRECISION;
        long ae = aq + al - 1L, be = bq + bl - 1L;
        if (ae - be >= PRECISION + 2L) {
            return finishOperand(target, a, aNegative);
        }
        if (be - ae >= PRECISION + 2L) {
            return finishOperand(target, b, bNegative);
        }
        int span = alignedSpan(ae, be, aq, bq, aNegative == bNegative);
        long[] work = workspace(target, RESULT + Math.max(WORDS, span));
        readMagnitude(a, work, LEFT);
        readMagnitude(b, work, RIGHT);
        return finishAlignedSum(target, work, al, aq, ae, aNegative, bl, bq, be, bNegative, span);
    }

    private static MutableBinary1280 finishAlignedSum(MutableBinary1280 target, long[] work,
            int al, long aq, long ae, boolean aNegative, int bl, long bq, long be, boolean bNegative, int span) {
        int signedLength = sumInto(work, LEFT, groups(al), aq, ae, aNegative,
                RIGHT, groups(bl), bq, be, bNegative, RESULT, span);
        if (signedLength == 0) {
            return special(target, false, 0, false);
        }
        boolean negative = signedLength > 0 ? aNegative : bNegative;
        return finishDyadic(target, work, RESULT, Math.abs(signedLength), Math.min(aq, bq), negative);
    }

    private static long[] workspace(MutableBinary1280 target, int capacity) {
        return target.workspace(capacity);
    }

    private static MutableBinary1280 special(MutableBinary1280 target, boolean negative, int exponent, boolean nan) {
        return nan ? target.setCanonicalNaN() : target.setSpecial(negative, exponent, false);
    }

    private static MutableBinary1280 finishOperand(MutableBinary1280 target, MutableBinary1280 value, boolean negative) {
        long top = rawWord(value, 0);
        return finishTop(target, value, top, (top & Long.MAX_VALUE) | (negative ? Long.MIN_VALUE : 0));
    }

    private static MutableBinary1280 finishTop(MutableBinary1280 target, MutableBinary1280 value, long oldTop, long newTop) {
        if (target != value) {
            target.copyWordsFrom(value);
        }
        if (newTop != oldTop) {
            target.setRawWord(0, newTop);
        }
        return target;
    }

    private static MutableBinary1280 finishWords(MutableBinary1280 target, long[] words, int offset) {
        target.writeWords(words, offset);
        return target;
    }

    private static MutableBinary1280 finishDyadic(MutableBinary1280 target, long[] work,
            int source, int length, long scale, boolean negative) {
        roundDyadicInto(negative, work, source, length, scale, 0, work, RESULT);
        return finishWords(target, work, RESULT);
    }

    private static int classify(MutableBinary1280 value, long top, int encoded) {
        if (encoded == 0) {
            return emptyFraction(value, top) ? ZERO_VALUE : FINITE_NONZERO;
        }
        if (encoded == EXPONENT_MASK) {
            return emptyFraction(value, top) ? INFINITY_VALUE : NAN_VALUE;
        }
        return FINITE_NONZERO;
    }

    private static int classify(Binary1280 value, long top, int encoded) {
        if (encoded == 0) {
            return (top & FRACTION_MASK) == 0 && value.emptyFraction() ? ZERO_VALUE : FINITE_NONZERO;
        }
        if (encoded == EXPONENT_MASK) {
            return (top & FRACTION_MASK) == 0 && value.emptyFraction() ? INFINITY_VALUE : NAN_VALUE;
        }
        return FINITE_NONZERO;
    }

    private static int groups(int bits) {
        return (bits + 63) >>> 6;
    }

    /** Compares left with right shifted by a nonnegative number of bits. */
    private static int compareShifted(long[] work, int left, int leftBits, int right, int rightBits, int shift) {
        int shiftedBits = rightBits == 0 ? 0 : rightBits + shift;
        if (leftBits != shiftedBits) {
            return Integer.compare(leftBits, shiftedBits);
        }
        int rightLength = groups(rightBits);
        for (int i = groups(leftBits) - 1; i >= 0; i--) {
            int order = Long.compareUnsigned(work[left + i], rangeWord(work, right, rightLength, i, -shift));
            if (order != 0) {
                return order;
            }
        }
        return 0;
    }

    private static long scaleExponent(int encoded) {
        return encoded == 0 ? QMIN : encoded - (long) BIAS - FRACTION_BITS;
    }

    private static boolean emptyFraction(MutableBinary1280 value, long top) {
        return (top & FRACTION_MASK) == 0 && value.emptyFraction();
    }

    private static void readMagnitude(MutableBinary1280 value, long[] words, int offset) {
        long top = rawWord(value, 0);
        int encoded = (int) ((top >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        value.copyLowerWords(words, offset);
        words[offset + WORDS - 1] = (top & FRACTION_MASK) | (encoded == 0 ? 0 : HIDDEN_BIT);
    }

    private static void readMagnitude(Binary1280 value, long[] words, int offset) {
        value.copyLowerWords(words, offset);
        words[offset + WORDS - 1] = value.getSignificandLong(0);
    }

    private static void readNativeMagnitude(Binary<?> value, long[] words, int offset) {
        if (value instanceof MutableBinary1280 mutable) {
            readMagnitude(mutable, words, offset);
        } else {
            readMagnitude((Binary1280) value, words, offset);
        }
    }

    private static int nativeBits(Binary<?> value, long top, int encoded) {
        if (encoded != 0) {
            return PRECISION;
        }
        return value instanceof MutableBinary1280 mutable ? fractionBitLength(mutable, top)
                : Binary1280Encoding.fractionBitLength((Binary1280) value, top);
    }

    private static long nativeTop(Binary<?> value) {
        return value instanceof MutableBinary1280 mutable ? mutable.getRawLong(0) : ((Binary1280) value).getRawLong(0);
    }

    private static int classifyNative(Binary<?> value, long top, int encoded) {
        return value instanceof MutableBinary1280 mutable ? classify(mutable, top, encoded)
                : classify((Binary1280) value, top, encoded);
    }

    private static MutableBinary1280 finishNative(MutableBinary1280 target, Binary<?> value, long top) {
        return value instanceof MutableBinary1280 mutable ? finishTop(target, mutable, top, top)
                : target.writeFrom((Binary1280) value, top);
    }

    private static int bitLength(long[] words, int offset, int length) {
        while (length > 0 && words[offset + length - 1] == 0) {
            length--;
        }
        return length == 0 ? 0
                : (length - 1) * Long.SIZE + Long.SIZE
                        - Long.numberOfLeadingZeros(words[offset + length - 1]);
    }

    // Mirrors Binary1280Arithmetic.addSameExponent and addSubnormal.
    private static MutableBinary1280 addSameExponent(MutableBinary1280 target,
            MutableBinary1280 a, MutableBinary1280 b, boolean aNegative, boolean bNegative,
            long ar, long br, int encoded) {
        long hidden = encoded == 0 ? 0 : HIDDEN_BIT;
        long atop = (ar & FRACTION_MASK) | hidden, btop = (br & FRACTION_MASK) | hidden;
        if (aNegative == bNegative) {
            if (encoded == EXPONENT_MASK - 1) {
                return special(target, aNegative, EXPONENT_MASK, false);
            }
            long[] work = workspace(target, WORDS);
            addEqualScale(work, a, atop, b, btop);
            if (encoded != 0) {
                return encodeCarriedSum(target, work, aNegative, encoded + 1);
            }
            work[WORDS - 1] |= aNegative ? Long.MIN_VALUE : 0;
            return finishWords(target, work, 0);
        }

        int highest = highestDifferentWord(a, atop, b, btop);
        if (highest < 0) {
            return special(target, false, 0, false);
        }
        long aw = finiteWord(a, atop, highest), bw = finiteWord(b, btop, highest);
        boolean aLarger = Long.compareUnsigned(aw, bw) > 0;
        boolean negative = aLarger ? aNegative : bNegative;
        if (highest == 0) {
            return encodeExactWord(target, negative, aLarger ? aw - bw : bw - aw, scaleExponent(encoded));
        }

        long[] work = workspace(target, WORDS);
        if (aLarger) {
            subtractEqualScale(work, a, atop, b, btop, highest);
        } else {
            subtractEqualScale(work, b, btop, a, atop, highest);
        }
        return encodeDifference(target, work, negative, encoded);
    }

    private static MutableBinary1280 encodeDifference(MutableBinary1280 target, long[] work,
            boolean negative, int encoded) {
        long sign = negative ? Long.MIN_VALUE : 0;
        if (encoded <= 1) {
            work[WORDS - 1] |= sign;
        } else {
            int length = bitLength(work, 0, WORDS);
            int shift = Math.min(PRECISION - length, encoded - 1);
            shiftLeft(work, 0, WORDS, shift);
            long resultEncoded = work[WORDS - 1] >= HIDDEN_BIT ? encoded - shift : 0;
            work[WORDS - 1] = sign | (resultEncoded << TOP_FRACTION_BITS) | (work[WORDS - 1] & FRACTION_MASK);
        }
        return finishWords(target, work, 0);
    }

    private static MutableBinary1280 addAtMinimumScale(MutableBinary1280 target,
            MutableBinary1280 normal, MutableBinary1280 subnormal, boolean negative, boolean subnormalNegative,
            long normalRaw, long subnormalRaw) {
        long normalTop = (normalRaw & FRACTION_MASK) | HIDDEN_BIT;
        long subnormalTop = subnormalRaw & FRACTION_MASK;
        long[] work = workspace(target, WORDS);
        if (negative == subnormalNegative) {
            addEqualScale(work, normal, normalTop, subnormal, subnormalTop);
            if ((work[WORDS - 1] & (HIDDEN_BIT << 1)) != 0) {
                return encodeCarriedSum(target, work, negative, 2);
            }
        } else {
            subtractEqualScale(work, normal, normalTop, subnormal, subnormalTop, WORDS - 1);
        }
        work[WORDS - 1] |= negative ? Long.MIN_VALUE : 0;
        return finishWords(target, work, 0);
    }

    private static int highestDifferentWord(MutableBinary1280 a, long atop, MutableBinary1280 b, long btop) {
        if (atop != btop) {
            return WORDS - 1;
        }
        if (a.sameMiddleWords(b)) {
            return rawWord(a, WORDS - 1) == rawWord(b, WORDS - 1) ? -1 : 0;
        }
        for (int i = WORDS - 2; i > 0; i--) {
            if (finiteWord(a, atop, i) != finiteWord(b, btop, i)) {
                return i;
            }
        }
        return 0;
    }

    private static void addEqualScale(long[] work, MutableBinary1280 a, long atop, MutableBinary1280 b, long btop) {
        long carry = 0;
        for (int i = 0; i < WORDS; i++) {
            long x = finiteWord(a, atop, i), y = finiteWord(b, btop, i);
            long partial = x + y;
            work[i] = partial + carry;
            carry = Long.compareUnsigned(partial, x) < 0 || Long.compareUnsigned(work[i], partial) < 0 ? 1 : 0;
        }
    }

    private static void subtractEqualScale(long[] work, MutableBinary1280 a, long atop,
            MutableBinary1280 b, long btop, int highest) {
        long borrow = 0;
        for (int i = 0; i <= highest; i++) {
            long x = finiteWord(a, atop, i), y = finiteWord(b, btop, i);
            long difference = x - y;
            work[i] = difference - borrow;
            borrow = Long.compareUnsigned(x, y) < 0 || Long.compareUnsigned(difference, borrow) < 0 ? 1 : 0;
        }
        clear(work, highest + 1, WORDS - highest - 1);
    }

    private static MutableBinary1280 encodeCarriedSum(MutableBinary1280 target, long[] work,
            boolean negative, int encoded) {
        boolean increment = (work[0] & 3) == 3;
        for (int i = 0; i < WORDS - 1; i++) {
            work[i] = (work[i] >>> 1) | (work[i + 1] << 63);
        }
        work[WORDS - 1] >>>= 1;
        if (increment) {
            incrementMagnitude(work, 0);
        }
        return encodeNormal(target, work, 0, negative, encoded);
    }

    /** Encodes an exact nonzero one-word magnitude, including a subnormal spanning two raw words. */
    private static MutableBinary1280 encodeExactWord(MutableBinary1280 target, boolean negative, long magnitude, long scale) {
        long sign = negative ? Long.MIN_VALUE : 0;
        int length = Long.SIZE - Long.numberOfLeadingZeros(magnitude);
        long exponent = scale + length - 1L;
        if (exponent >= EMIN) {
            int bits = TOP_FRACTION_BITS + 1 - length;
            long top = bits >= 0 ? magnitude << bits : magnitude >>> -bits;
            long middle = bits >= 0 ? 0 : magnitude << (Long.SIZE + bits);
            return finishTop3(target, sign | ((exponent + BIAS) << TOP_FRACTION_BITS) | (top & FRACTION_MASK),
                    middle, 0);
        }
        int offset = Math.toIntExact(scale - QMIN);
        int index = WORDS - 1 - (offset >>> 6);
        int bits = offset & 63;
        long low = magnitude << bits, upper = bits == 0 ? 0 : magnitude >>> (Long.SIZE - bits);
        return finishPair(target, sign, index, low, upper);
    }

    private static MutableBinary1280 addAtFarBoundary(
            MutableBinary1280 target, MutableBinary1280 high, long highRaw, int highEncoded,
            MutableBinary1280 low, boolean highNegative, boolean lowNegative) {
        if (highNegative != lowNegative && (highRaw & FRACTION_MASK) == 0
                && emptyFraction(high, highRaw) && !emptyFraction(low, rawWord(low, 0))) {
            return belowNormalPowerOfTwo(target, highEncoded, highNegative);
        }
        return finishOperand(target, high, highNegative);
    }

    private static MutableBinary1280 belowNormalPowerOfTwo(MutableBinary1280 target, int highEncoded, boolean negative) {
        long top = (negative ? Long.MIN_VALUE : 0)
                | ((long) (highEncoded - 1) << TOP_FRACTION_BITS) | FRACTION_MASK;
        return finishWords(target, top, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L,
                -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L);
    }

    private static MutableBinary1280 addNearNormal(
            MutableBinary1280 target, MutableBinary1280 high, boolean highNegative,
            MutableBinary1280 low, int lowEncoded, boolean lowNegative, int gap) {
        boolean adding = highNegative == lowNegative;
        int count = (PRECISION + gap + (adding ? 1 : 0) + Long.SIZE - 1) / Long.SIZE;
        long[] work = workspace(target, count);
        long highTop = (rawWord(high, 0) & FRACTION_MASK) | HIDDEN_BIT;
        long lowTop = (rawWord(low, 0) & FRACTION_MASK) | HIDDEN_BIT;
        long previous = 0, carry = 0;
        for (int i = 0; i < WORDS; i++) {
            long source = finiteWord(high, highTop, i);
            long x = (source << gap) | previous;
            previous = source >>> (Long.SIZE - gap);
            long y = finiteWord(low, lowTop, i);
            if (adding) {
                long partial = x + y, next = partial + carry;
                work[i] = next;
                carry = Long.compareUnsigned(partial, x) < 0
                        || Long.compareUnsigned(next, partial) < 0 ? 1 : 0;
            } else {
                long difference = x - y;
                work[i] = difference - carry;
                carry = Long.compareUnsigned(x, y) < 0
                        || Long.compareUnsigned(difference, carry) < 0 ? 1 : 0;
            }
        }
        if (count > WORDS) {
            work[WORDS] = adding ? previous + carry : previous - carry;
        }
        long scale = lowEncoded - (long) BIAS - FRACTION_BITS;
        roundDyadicInto(highNegative, work, 0, count, scale, 0, work, 0);
        return finishWords(target, work, 0);
    }

    private static long finiteWord(MutableBinary1280 value, long top, int index) {
        return index == WORDS - 1 ? top : rawWord(value, WORDS - 1 - index);
    }

    private static int alignedSpan(long ae, long be, long aq, long bq, boolean adding) {
        long scale = Math.min(aq, bq);
        return Math.toIntExact((Math.max(ae, be) - scale + 1 + (adding ? 1 : 0) + 63) >>> 6);
    }

    /** Returns the written length, negated if an opposite-sign right operand dominated. */
    private static int sumInto(long[] words, int a, int al, long aq, long ae, boolean aNegative,
            int b, int bl, long bq, long be, boolean bNegative, int out, int span) {
        long scale = Math.min(aq, bq);
        int ashift = Math.toIntExact(aq - scale), bshift = Math.toIntExact(bq - scale);
        boolean adding = aNegative == bNegative;
        int order = 1;
        if (!adding) {
            order = Long.compare(ae, be);
            if (order == 0) {
                // Equal higher words cancel; the first differing word absorbs any borrow.
                do {
                    if (span == 0) {
                        return 0;
                    }
                    span--;
                    order = Long.compareUnsigned(rangeWord(words, a, al, span, -ashift),
                            rangeWord(words, b, bl, span, -bshift));
                } while (order == 0);
                span++;
            }
        }
        long carry = 0;
        for (int i = 0; i < span; i++) {
            long x = rangeWord(words, a, al, i, -ashift);
            long y = rangeWord(words, b, bl, i, -bshift);
            if (adding) {
                long sum = x + y, next = sum + carry;
                words[out + i] = next;
                carry = Long.compareUnsigned(sum, x) < 0 || Long.compareUnsigned(next, sum) < 0 ? 1 : 0;
            } else {
                long high = order > 0 ? x : y, low = order > 0 ? y : x;
                long difference = high - low;
                words[out + i] = difference - carry;
                carry = Long.compareUnsigned(high, low) < 0
                        || Long.compareUnsigned(difference, carry) < 0 ? 1 : 0;
            }
        }
        return order > 0 ? span : -span;
    }

    static MutableBinary1280 multiply(MutableBinary1280 a, MutableBinary1280 b) {
        MutableBinary1280 result = MutableBinary1280.empty();
        multiply(result, a, b);
        return result.finishTemporary();
    }

    static MutableBinary1280 multiplyAssign(MutableBinary1280 target, MutableBinary1280 other) {
        multiply(target, target, other);
        return target;
    }

    private static MutableBinary1280 multiply(MutableBinary1280 target, MutableBinary1280 a, MutableBinary1280 b) {
        long ar = rawWord(a, 0), br = rawWord(b, 0);
        int ae = (int) ((ar >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int be = (int) ((br >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int ak = classify(a, ar, ae), bk = classify(b, br, be);
        boolean negative = (ar < 0) ^ (br < 0);
        if (invalidProduct(ak, bk)) {
            return special(target, false, EXPONENT_MASK, true);
        }
        if (ak == INFINITY_VALUE || bk == INFINITY_VALUE) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        if (ak == ZERO_VALUE || bk == ZERO_VALUE) {
            return special(target, negative, 0, false);
        }

        long aw = a.compactNormalSignificand();
        if (aw != 0) {
            long bw = b.compactNormalSignificand();
            if (bw != 0) {
                long scale = scaleExponent(ae) + scaleExponent(be)
                        + 2L * (PRECISION - Long.SIZE);
                return multiplyShortWords(target, negative, aw, bw, scale);
            }
            return multiplyWordByValue(
                    target, negative, aw, scaleExponent(ae) + PRECISION - Long.SIZE, b, be);
        }

        long scale = scaleExponent(ae) + scaleExponent(be);
        boolean aDense = rawWord(a, WORDS - 1) != 0, bDense = rawWord(b, WORDS - 1) != 0;
        if (aDense && bDense && ae != 0 && be != 0) {
            long exponentSum = scale + 2L * FRACTION_BITS;
            if (exponentSum >= EMIN && exponentSum < EMAX) {
                return multiplyWindow(target, a, b, negative, scale);
            }
        }
        long bw = b.compactNormalSignificand();
        if (bw != 0) {
            return multiplyWordByValue(
                    target, negative, bw, scaleExponent(be) + PRECISION - Long.SIZE, a, ae);
        }
        if (aDense != bDense && (aDense ? ae : be) != 0) {
            MutableBinary1280 dense = aDense ? a : b;
            long low = (aDense ? b : a).compact65NormalLow();
            if (low != 0) {
                return multiply65Dense(target, negative, low, dense, scale + PRECISION - 65L);
            }
        }

        return multiplyExact(target, a, b, negative, scale);
    }

    private static boolean invalidProduct(int left, int right) {
        return left == NAN_VALUE || right == NAN_VALUE
                || left == ZERO_VALUE && right == INFINITY_VALUE || left == INFINITY_VALUE && right == ZERO_VALUE;
    }

    static MutableBinary1280 multiply(MutableBinary1280 a, Binary1280 b) {
        return multiplyMixed(MutableBinary1280.empty(), a, b).finishTemporary();
    }

    static MutableBinary1280 multiplyAssign(MutableBinary1280 target, Binary1280 b) {
        return multiplyMixed(target, target, b);
    }

    private static MutableBinary1280 multiplyMixed(MutableBinary1280 target, MutableBinary1280 a, Binary1280 b) {
        long ar = a.getRawLong(0), br = b.getRawLong(0);
        int ae = encodedExponent(ar), be = encodedExponent(br);
        int ak = classify(a, ar, ae), bk = classify(b, br, be);
        boolean negative = (ar ^ br) < 0;
        if (invalidProduct(ak, bk)) {
            return target.setCanonicalNaN();
        }
        if (ak == INFINITY_VALUE || bk == INFINITY_VALUE) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        if (ak == ZERO_VALUE || bk == ZERO_VALUE) {
            return special(target, negative, 0, false);
        }
        long as = scaleExponent(ae), bs = scaleExponent(be), scale = as + bs;
        long aw = a.compactNormalSignificand();
        if (aw != 0) {
            long bw = b.compactNormalSignificand();
            return bw != 0 ? multiplyShortWords(target, negative, aw, bw, scale + 2L * (PRECISION - Long.SIZE))
                    : multiplyWordByValue(target, negative, aw, as + PRECISION - Long.SIZE, b, be);
        }
        boolean aDense = a.getRawLong(WORDS - 1) != 0, bDense = b.getRawLong(WORDS - 1) != 0;
        if (aDense && bDense && ae != 0 && be != 0) {
            long exponentSum = scale + 2L * FRACTION_BITS;
            if (exponentSum >= EMIN && exponentSum < EMAX) {
                return multiplyWindow(target, a, b, negative, scale);
            }
        }
        long bw = b.compactNormalSignificand();
        if (bw != 0) {
            return multiplyWordByValue(target, negative, bw, bs + PRECISION - Long.SIZE, a, ae);
        }
        if (aDense && !bDense && ae != 0) {
            long low = b.compact65NormalLow();
            if (low != 0) {
                return multiply65Dense(target, negative, low, a, scale + PRECISION - 65L);
            }
        }
        if (bDense && !aDense && be != 0) {
            long low = a.compact65NormalLow();
            if (low != 0) {
                return multiply65Dense(target, negative, low, b, scale + PRECISION - 65L);
            }
        }
        return multiplyExact(target, a, b, negative, scale);
    }

    private static MutableBinary1280 multiplyExact(
            MutableBinary1280 target, MutableBinary1280 a, MutableBinary1280 b, boolean negative, long scale) {
        long[] work = workspace(target, RESULT + 2 * WORDS);
        readMagnitude(a, work, LEFT);
        readMagnitude(b, work, RIGHT);
        return finishExactProduct(target, work, negative, scale);
    }

    private static MutableBinary1280 multiplyExact(
            MutableBinary1280 target, MutableBinary1280 a, Binary1280 b, boolean negative, long scale) {
        long[] work = workspace(target, RESULT + 2 * WORDS);
        readMagnitude(a, work, LEFT);
        readMagnitude(b, work, RIGHT);
        return finishExactProduct(target, work, negative, scale);
    }

    private static MutableBinary1280 finishExactProduct(MutableBinary1280 target, long[] work,
            boolean negative, long scale) {
        int af = lowZeroGroups(work, LEFT), bf = lowZeroGroups(work, RIGHT);
        int count = multiplyExactInto(work, af, bf, RESULT);
        return finishDyadic(target, work, RESULT, count, scale + (af + bf) * (long) Long.SIZE, negative);
    }

    private static MutableBinary1280 multiplyShortWords(
            MutableBinary1280 target, boolean negative, long a, long b, long scale) {
        long low = a * b, high = Math.unsignedMultiplyHigh(a, b);
        int length = high < 0 ? 128 : 127;
        long exponent = scale + length - 1L;
        if (exponent > EMAX) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        if (exponent < EMIN) {
            long[] work = workspace(target, 22);
            work[0] = low;
            work[1] = high;
            roundDyadicInto(negative, work, 0, 2, scale, 0, work, 2);
            return finishWords(target, work, 2);
        }
        int left = (PRECISION - length) % Long.SIZE;
        int right = Long.SIZE - left;
        long top = (negative ? Long.MIN_VALUE : 0) | ((exponent + BIAS) << TOP_FRACTION_BITS)
                | ((high >>> right) & FRACTION_MASK);
        long middle = (high << left) | (low >>> right);
        long bottom = low << left;
        return finishTop3(target, top, middle, bottom);
    }

    private static MutableBinary1280 finishTop3(MutableBinary1280 target, long top, long middle, long bottom) {
        return finishWords(target, top, middle, bottom, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    private static MutableBinary1280 finishWords(MutableBinary1280 target, long w0, long w1, long w2, long w3,
            long w4, long w5, long w6, long w7, long w8, long w9, long w10, long w11, long w12,
            long w13, long w14, long w15, long w16, long w17, long w18, long w19) {
        return target.setRawWords(w0, w1, w2, w3, w4, w5, w6, w7, w8, w9,
                w10, w11, w12, w13, w14, w15, w16, w17, w18, w19);
    }

    private static MutableBinary1280 multiplyWordByValue(
            MutableBinary1280 target, boolean negative, long word, long wordScale,
            Binary1280 value, int encoded) {
        long top = value.getSignificandLong(0);
        int first = 0;
        while (first < WORDS - 1 && finiteWord(value, top, first) == 0) {
            first++;
        }
        int last = WORDS - 1;
        while (last > first && finiteWord(value, top, last) == 0) {
            last--;
        }
        long[] work = workspace(target, Math.max(WORDS, last - first + 2));
        long carry = 0;
        for (int i = first; i <= last; i++) {
            long part = finiteWord(value, top, i);
            long low = word * part, next = low + carry;
            work[i - first] = next;
            carry = Math.unsignedMultiplyHigh(word, part) + (Long.compareUnsigned(next, low) < 0 ? 1 : 0);
        }
        int count = last - first + 1;
        if (carry != 0) {
            work[count++] = carry;
        }
        long scale = scaleExponent(encoded) + wordScale + (long) first * Long.SIZE;
        roundDyadicInto(negative, work, 0, count, scale, 0, work, 0);
        return finishWords(target, work, 0);
    }

    private static long finiteWord(Binary1280 value, long top, int index) {
        return index == WORDS - 1 ? top : value.getRawLong(WORDS - 1 - index);
    }

    private static MutableBinary1280 multiplyWordByValue(
            MutableBinary1280 target, boolean negative, long word, long wordScale,
            MutableBinary1280 value, int encoded) {
        long top = (rawWord(value, 0) & FRACTION_MASK) | (encoded == 0 ? 0 : HIDDEN_BIT);
        int first = 0;
        while (first < WORDS - 1 && finiteWord(value, top, first) == 0) {
            first++;
        }
        int last = WORDS - 1;
        while (last >= first && finiteWord(value, top, last) == 0) {
            last--;
        }
        long[] work = workspace(target, Math.max(WORDS, last - first + 2));
        long carry = 0;
        for (int i = first; i <= last; i++) {
            long part = finiteWord(value, top, i);
            long low = word * part;
            long next = low + carry;
            work[i - first] = next;
            carry = Math.unsignedMultiplyHigh(word, part)
                    + (Long.compareUnsigned(next, low) < 0 ? 1 : 0);
        }
        int count = last - first + 1;
        if (carry != 0) {
            work[count++] = carry;
        }
        long scale = scaleExponent(encoded) + wordScale + (long) first * Long.SIZE;
        roundDyadicInto(negative, work, 0, count, scale, 0, work, 0);
        return finishWords(target, work, 0);
    }

    private static MutableBinary1280 multiply65Dense(
            MutableBinary1280 target, boolean negative, long low, MutableBinary1280 dense, long scale) {
        long[] work = workspace(target, WORDS + 1);
        long top = (rawWord(dense, 0) & FRACTION_MASK) | HIDDEN_BIT;
        long carry = 0, previous = 0;
        for (int i = 0; i < WORDS; i++) {
            long word = finiteWord(dense, top, i);
            long product = low * word;
            long sum = product + previous, next = sum + carry;
            carry = Math.unsignedMultiplyHigh(low, word)
                    + (Long.compareUnsigned(sum, product) < 0 ? 1 : 0)
                    + (Long.compareUnsigned(next, sum) < 0 ? 1 : 0);
            work[i] = next;
            previous = word;
        }
        work[WORDS] = carry + previous;
        return finish65Dense(target, work, negative, scale);
    }

    private static MutableBinary1280 multiply65Dense(
            MutableBinary1280 target, boolean negative, long low, Binary1280 dense, long scale) {
        long[] work = workspace(target, WORDS + 1);
        long top = dense.getSignificandLong(0);
        long carry = 0, previous = 0;
        for (int i = 0; i < WORDS; i++) {
            long word = finiteWord(dense, top, i);
            long product = low * word;
            long sum = product + previous, next = sum + carry;
            carry = Math.unsignedMultiplyHigh(low, word)
                    + (Long.compareUnsigned(sum, product) < 0 ? 1 : 0)
                    + (Long.compareUnsigned(next, sum) < 0 ? 1 : 0);
            work[i] = next;
            previous = word;
        }
        work[WORDS] = carry + previous;
        return finish65Dense(target, work, negative, scale);
    }

    private static MutableBinary1280 finish65Dense(MutableBinary1280 target, long[] work, boolean negative, long scale) {
        int discarded = (work[WORDS] & (HIDDEN_BIT << 1)) == 0 ? 64 : 65;
        long exponent = scale + discarded + FRACTION_BITS;
        if (exponent < EMIN) {
            roundDyadicInto(negative, work, 0, WORDS + 1, scale, 0, work, 0);
            return finishWords(target, work, 0);
        }
        boolean increment;
        if (discarded == 64) {
            increment = work[0] < 0 && ((work[0] << 1) != 0 || (work[1] & 1) != 0);
            System.arraycopy(work, 1, work, 0, WORDS);
        } else {
            increment = (work[1] & 1) != 0 && (work[0] != 0 || (work[1] & 2) != 0);
            for (int i = 0; i < WORDS - 1; i++) {
                work[i] = (work[i + 1] >>> 1) | (work[i + 2] << 63);
            }
            work[WORDS - 1] = work[WORDS] >>> 1;
        }
        return finishNormalProduct(target, work, 0, negative, exponent, increment);
    }

    private static MutableBinary1280 multiplyWindow(
            MutableBinary1280 target, MutableBinary1280 a, MutableBinary1280 b, boolean negative, long scale) {
        long[] work = workspace(target, 2 * WORDS + 2);
        readMagnitude(b, work, LEFT);
        MutableBinary1280 rounded = roundWindow(target, a, negative, scale, work);
        return rounded != null ? rounded : multiplyExact(target, a, b, negative, scale);
    }

    private static MutableBinary1280 multiplyWindow(
            MutableBinary1280 target, MutableBinary1280 a, Binary1280 b, boolean negative, long scale) {
        long[] work = workspace(target, 2 * WORDS + 2);
        readMagnitude(b, work, LEFT);
        MutableBinary1280 rounded = roundWindow(target, a, negative, scale, work);
        return rounded != null ? rounded : multiplyExact(target, a, b, negative, scale);
    }

    private static MutableBinary1280 roundWindow(MutableBinary1280 target, MutableBinary1280 a,
            boolean negative, long scale, long[] work) {
        int firstColumn = WORDS - 2;
        int window = WORDS, windowLength = 2 * WORDS - firstColumn;
        clear(work, window, windowLength);
        long atop = (rawWord(a, 0) & FRACTION_MASK) | HIDDEN_BIT;
        for (int i = 0; i < WORDS; i++) {
            long x = finiteWord(a, atop, i), carry = 0;
            int start = Math.max(0, firstColumn - i);
            for (int j = start; j < WORDS; j++) {
                long y = work[j];
                int index = i + j - firstColumn;
                long low = x * y, high = Math.unsignedMultiplyHigh(x, y);
                long sum = low + work[window + index], next = sum + carry;
                carry = high + (Long.compareUnsigned(sum, low) < 0 ? 1L : 0L)
                        + (Long.compareUnsigned(next, sum) < 0 ? 1L : 0L);
                work[window + index] = next;
            }
            work[window + i + WORDS - firstColumn] = carry;
        }
        long windowScale = scale + (long) firstColumn * Long.SIZE;
        int discarded = bitLength(work, window, windowLength) - PRECISION;
        int guardShift = discarded - Long.SIZE - 1;
        long guardAndAbove = work[window + 1] >>> guardShift;
        boolean increment = (guardAndAbove & 1) != 0;
        // The omitted columns contribute less than WORDS units to the second window word.
        boolean spansGuard = ((work[window + 1] + WORDS) >>> guardShift) != guardAndAbove;
        boolean lowerRoundsDownAtTie = increment && (guardAndAbove & 2) == 0
                && work[window] == 0 && (work[window + 1] & ((1L << guardShift) - 1)) == 0;
        if (spansGuard || lowerRoundsDownAtTie) {
            return null;
        }
        int shift = discarded - Long.SIZE, complement = Long.SIZE - shift;
        for (int i = window; i < window + WORDS; i++) {
            work[i] = (work[i + 1] >>> shift) | (work[i + 2] << complement);
        }
        return finishNormalProduct(target, work, window, negative, windowScale + discarded + FRACTION_BITS, increment);
    }

    private static MutableBinary1280 finishNormalProduct(MutableBinary1280 target, long[] work, int offset,
            boolean negative, long exponent, boolean increment) {
        if (increment) {
            incrementMagnitude(work, offset);
            if ((work[offset + WORDS - 1] & (HIDDEN_BIT << 1)) != 0) {
                exponent++;
            }
        }
        if (exponent > EMAX) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        return encodeNormal(target, work, offset, negative, exponent + BIAS);
    }

    private static void incrementMagnitude(long[] words, int offset) {
        for (int i = offset; i < offset + WORDS; i++) {
            if (++words[i] != 0) {
                break;
            }
        }
    }

    private static MutableBinary1280 encodeNormal(MutableBinary1280 target, long[] work, int offset,
            boolean negative, long encoded) {
        int top = offset + WORDS - 1;
        work[top] = (negative ? Long.MIN_VALUE : 0)
                | (encoded << TOP_FRACTION_BITS) | (work[top] & FRACTION_MASK);
        return finishWords(target, work, offset);
    }

    private static int multiplyInto(long[] work, int a, int alength, int b, int blength, int out) {
        int count = alength + blength;
        clear(work, out, count);
        for (int i = 0; i < alength; i++) {
            long x = work[a + i];
            long carry = 0;
            for (int j = 0; j < blength; j++) {
                long y = work[b + j];
                long low = x * y, high = Math.unsignedMultiplyHigh(x, y);
                int at = out + i + j;
                long sum = low + work[at];
                high += Long.compareUnsigned(sum, low) < 0 ? 1 : 0;
                long next = sum + carry;
                high += Long.compareUnsigned(next, sum) < 0 ? 1 : 0;
                work[at] = next;
                carry = high;
            }
            work[out + i + blength] = carry;
        }
        return count;
    }

    private static int multiplyExactInto(long[] work, int leftFirst, int rightFirst, int out) {
        int left = LEFT + leftFirst, right = RIGHT + rightFirst;
        int al = groups(bitLength(work, left, WORDS - leftFirst));
        int bl = groups(bitLength(work, right, WORDS - rightFirst));
        return multiplyInto(work, left, al, right, bl, out);
    }

    private static int lowZeroGroups(long[] work, int offset) {
        int i = 0;
        while (i < WORDS - 1 && work[offset + i] == 0) {
            i++;
        }
        return i;
    }

    private static int trailingZeros(MutableBinary1280 value) {
        for (int i = 0; i < WORDS; i++) {
            long word = value.magnitudeWord(i);
            if (word != 0) {
                return i * Long.SIZE + Long.numberOfTrailingZeros(word);
            }
        }
        return 0;
    }

    private static void compact(long[] words, int offset, int zeros) {
        if (zeros != 0) {
            for (int i = 0; i < WORDS; i++) {
                words[offset + i] = rangeWord(words, offset, WORDS, i, zeros);
            }
        }
    }

    static MutableBinary1280 fma(MutableBinary1280 a, MutableBinary1280 b, MutableBinary1280 c) {
        MutableBinary1280 result = MutableBinary1280.empty();
        fma(result, a, b, c);
        return result.finishTemporary();
    }

    static MutableBinary1280 fmaAssign(
            MutableBinary1280 target, MutableBinary1280 multiplier, MutableBinary1280 addend) {
        fma(target, target, multiplier, addend);
        return target;
    }

    private static MutableBinary1280 fma(MutableBinary1280 target,
            MutableBinary1280 a, MutableBinary1280 b, MutableBinary1280 c) {
        long ar = rawWord(a, 0), br = rawWord(b, 0), cr = rawWord(c, 0);
        int ae = (int) ((ar >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int be = (int) ((br >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int ce = (int) ((cr >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
        int ak = classify(a, ar, ae), bk = classify(b, br, be), ck = classify(c, cr, ce);
        boolean cZero = ck == ZERO_VALUE, cInfinite = ck == INFINITY_VALUE;
        boolean productNegative = (ar < 0) ^ (br < 0);
        boolean cNegative = cr < 0;
        if (ck == NAN_VALUE || invalidProduct(ak, bk)) {
            return special(target, false, EXPONENT_MASK, true);
        }
        if (ak == INFINITY_VALUE || bk == INFINITY_VALUE) {
            if (cInfinite && productNegative != cNegative) {
                return special(target, false, EXPONENT_MASK, true);
            }
            return special(target, productNegative, EXPONENT_MASK, false);
        }
        if (cInfinite) {
            return finishOperand(target, c, cNegative);
        }
        if (ak == ZERO_VALUE || bk == ZERO_VALUE) {
            if (cZero) {
                return special(target, productNegative && cNegative, 0, false);
            }
            return finishOperand(target, c, cNegative);
        }

        int aBits = ae == 0 ? fractionBitLength(a, ar) : PRECISION;
        int bBits = be == 0 ? fractionBitLength(b, br) : PRECISION;
        int af = trailingZeros(a) >>> 6, bf = trailingZeros(b) >>> 6;
        int al = groups(aBits) - af, bl = groups(bBits) - bf;
        int productCapacity = al + bl;
        long[] work = workspace(target, PRODUCT + (cZero ? Math.max(WORDS, productCapacity) : productCapacity));
        readMagnitude(a, work, LEFT);
        readMagnitude(b, work, RIGHT);
        int productCount = multiplyInto(work, LEFT + af, al, RIGHT + bf, bl, PRODUCT);
        long productScale = scaleExponent(ae) + scaleExponent(be) + (af + bf) * (long) Long.SIZE;
        int productBits = bitLength(work, PRODUCT, productCount);
        long productExponent = productScale + productBits - 1L;
        if (cZero) {
            roundDyadicInto(productNegative, work, PRODUCT, productCount, productScale, 0, work, PRODUCT);
            return finishWords(target, work, PRODUCT);
        }
        if (productExponent >= EMAX + 2L) {
            return special(target, productNegative, EXPONENT_MASK, false);
        }

        int cBits = ce == 0 ? fractionBitLength(c, cr) : PRECISION;
        long cScale = scaleExponent(ce), cExponent = cScale + cBits - 1L;
        long difference = productExponent - cExponent;
        if (difference <= -(PRECISION + 2L)) {
            return finishOperand(target, c, cNegative);
        }
        if (difference >= 2L * PRECISION + 1) {
            return finishFmaTail(target, productCount, productScale, productNegative, cNegative);
        }

        int span = alignedSpan(productExponent, cExponent, productScale, cScale,
                productNegative == cNegative);
        int productGroups = groups(productBits), sumOffset = PRODUCT + productGroups;
        // Only the exact product is live across this growth; the addend is read afterward.
        work = target.workspace(sumOffset + Math.max(WORDS, span), PRODUCT, productGroups);
        readMagnitude(c, work, RIGHT);
        return finishFmaAlignment(target, work, productGroups, productScale, productExponent, productNegative,
                cBits, cScale, cExponent, cNegative, sumOffset, span);
    }

    static MutableBinary1280 fmaMixed(Binary<?> a, Binary<?> b, Binary<?> c) {
        return fmaMixed(MutableBinary1280.empty(), a, b, c).finishTemporary();
    }

    static MutableBinary1280 fmaAssignMixed(MutableBinary1280 target, Binary<?> b, Binary<?> c) {
        return fmaMixed(target, target, b, c);
    }

    private static MutableBinary1280 fmaMixed(MutableBinary1280 target, Binary<?> a, Binary<?> b, Binary<?> c) {
        long ar = nativeTop(a), br = nativeTop(b), cr = nativeTop(c);
        int ae = encodedExponent(ar), be = encodedExponent(br), ce = encodedExponent(cr);
        int ak = classifyNative(a, ar, ae), bk = classifyNative(b, br, be), ck = classifyNative(c, cr, ce);
        boolean cZero = ck == ZERO_VALUE, cInfinite = ck == INFINITY_VALUE;
        boolean productNegative = (ar ^ br) < 0, cNegative = cr < 0;
        if (ck == NAN_VALUE || invalidProduct(ak, bk)) {
            return target.setCanonicalNaN();
        }
        if (ak == INFINITY_VALUE || bk == INFINITY_VALUE) {
            return cInfinite && productNegative != cNegative ? target.setCanonicalNaN()
                    : special(target, productNegative, EXPONENT_MASK, false);
        }
        if (cInfinite) {
            return finishNative(target, c, cr);
        }
        if (ak == ZERO_VALUE || bk == ZERO_VALUE) {
            return cZero ? special(target, productNegative && cNegative, 0, false) : finishNative(target, c, cr);
        }
        int af = nativeTrailingZeros(a) >>> 6, bf = nativeTrailingZeros(b) >>> 6;
        int al = groups(nativeBits(a, ar, ae)) - af, bl = groups(nativeBits(b, br, be)) - bf;
        int productCapacity = al + bl;
        long[] work = workspace(target, PRODUCT + (cZero ? Math.max(WORDS, productCapacity) : productCapacity));
        readNativeMagnitude(a, work, LEFT);
        readNativeMagnitude(b, work, RIGHT);
        int productCount = multiplyInto(work, LEFT + af, al, RIGHT + bf, bl, PRODUCT);
        long productScale = scaleExponent(ae) + scaleExponent(be) + (af + bf) * (long) Long.SIZE;
        int productBits = bitLength(work, PRODUCT, productCount);
        long productExponent = productScale + productBits - 1L;
        if (cZero) {
            roundDyadicInto(productNegative, work, PRODUCT, productCount, productScale, 0, work, PRODUCT);
            return finishWords(target, work, PRODUCT);
        }
        if (productExponent >= EMAX + 2L) {
            return special(target, productNegative, EXPONENT_MASK, false);
        }
        int cBits = nativeBits(c, cr, ce);
        long cScale = scaleExponent(ce), cExponent = cScale + cBits - 1L;
        long difference = productExponent - cExponent;
        if (difference <= -(PRECISION + 2L)) {
            return finishNative(target, c, cr);
        }
        if (difference >= 2L * PRECISION + 1) {
            return finishFmaTail(target, productCount, productScale, productNegative, cNegative);
        }
        int span = alignedSpan(productExponent, cExponent, productScale, cScale, productNegative == cNegative);
        int productGroups = groups(productBits), sumOffset = PRODUCT + productGroups;
        work = target.workspace(sumOffset + Math.max(WORDS, span), PRODUCT, productGroups);
        readNativeMagnitude(c, work, RIGHT);
        return finishFmaAlignment(target, work, productGroups, productScale, productExponent, productNegative,
                cBits, cScale, cExponent, cNegative, sumOffset, span);
    }

    private static int nativeTrailingZeros(Binary<?> value) {
        return value instanceof MutableBinary1280 mutable ? trailingZeros(mutable) : trailingZeros((Binary1280) value);
    }

    private static MutableBinary1280 finishFmaTail(MutableBinary1280 target, int productCount, long productScale,
            boolean productNegative, boolean cNegative) {
        int tailDirection = productNegative == cNegative ? 1 : -1;
        long[] work = target.workspace(PRODUCT + WORDS, PRODUCT, productCount);
        roundDyadicInto(productNegative, work, PRODUCT, productCount, productScale, tailDirection, work, PRODUCT);
        return finishWords(target, work, PRODUCT);
    }

    private static MutableBinary1280 finishFmaAlignment(MutableBinary1280 target, long[] work,
            int productGroups, long productScale, long productExponent, boolean productNegative,
            int cBits, long cScale, long cExponent, boolean cNegative, int sumOffset, int span) {
        int signedLength = sumInto(work, PRODUCT, productGroups, productScale, productExponent, productNegative,
                RIGHT, groups(cBits), cScale, cExponent, cNegative, sumOffset, span);
        if (signedLength == 0) {
            return special(target, false, 0, false);
        }
        boolean negative = signedLength > 0 ? productNegative : cNegative;
        roundDyadicInto(negative, work, sumOffset, Math.abs(signedLength), Math.min(productScale, cScale),
                0, work, sumOffset);
        return finishWords(target, work, sumOffset);
    }

    static MutableBinary1280 divide(MutableBinary1280 a, MutableBinary1280 b) {
        MutableBinary1280 result = MutableBinary1280.empty();
        divideKernel(result, a, b);
        return result.finishTemporary();
    }

    static MutableBinary1280 divideAssign(MutableBinary1280 target, MutableBinary1280 divisor) {
        divideKernel(target, target, divisor);
        return target;
    }

    private static MutableBinary1280 divideKernel(MutableBinary1280 target, MutableBinary1280 a, MutableBinary1280 b) {
        long ar = rawWord(a, 0), br = rawWord(b, 0);
        int ac = encodedExponent(ar), bc = encodedExponent(br);
        int ak = classify(a, ar, ac), bk = classify(b, br, bc);
        boolean negative = (ar ^ br) < 0;
        if (ak == NAN_VALUE || bk == NAN_VALUE || ak == bk && ak != FINITE_NONZERO) {
            return special(target, false, EXPONENT_MASK, true);
        }
        if (ak == INFINITY_VALUE || bk == ZERO_VALUE) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        if (ak == ZERO_VALUE || bk == INFINITY_VALUE) {
            return special(target, negative, 0, false);
        }

        int az = trailingZeros(a), bz = trailingZeros(b);
        int al = (ac == 0 ? fractionBitLength(a, ar) : PRECISION) - az;
        int bl = (bc == 0 ? fractionBitLength(b, br) : PRECISION) - bz;
        long scale = scaleExponent(ac) - scaleExponent(bc) + az - bz;
        long[] work = workspace(target, bl == 1 ? WORDS : RESULT);
        readMagnitude(a, work, LEFT);
        compact(work, LEFT, az);
        if (bl == 1) {
            roundDyadicInto(negative, work, LEFT, groups(al), scale, 0, work, LEFT);
            return finishWords(target, work, LEFT);
        }
        readMagnitude(b, work, RIGHT);
        compact(work, RIGHT, bz);
        return divideFinite(target, work, al, bl, scale, negative);
    }

    static MutableBinary1280 divide(MutableBinary1280 a, Binary1280 b) {
        return divideMixed(MutableBinary1280.empty(), a, b).finishTemporary();
    }

    static MutableBinary1280 divideAssign(MutableBinary1280 target, Binary1280 b) {
        return divideMixed(target, target, b);
    }

    private static MutableBinary1280 divideMixed(MutableBinary1280 target, MutableBinary1280 a, Binary1280 b) {
        long ar = a.getRawLong(0), br = b.getRawLong(0);
        int ac = encodedExponent(ar), bc = encodedExponent(br);
        int ak = classify(a, ar, ac), bk = classify(b, br, bc);
        boolean negative = (ar ^ br) < 0;
        if (ak == NAN_VALUE || bk == NAN_VALUE || ak == bk && ak != FINITE_NONZERO) {
            return target.setCanonicalNaN();
        }
        if (ak == INFINITY_VALUE || bk == ZERO_VALUE) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        if (ak == ZERO_VALUE || bk == INFINITY_VALUE) {
            return special(target, negative, 0, false);
        }
        int az = trailingZeros(a), bz = trailingZeros(b);
        int al = nativeBits(a, ar, ac) - az, bl = nativeBits(b, br, bc) - bz;
        long scale = scaleExponent(ac) - scaleExponent(bc) + az - bz;
        long[] work = workspace(target, bl == 1 ? WORDS : RESULT);
        readMagnitude(a, work, LEFT);
        compact(work, LEFT, az);
        if (bl == 1) {
            roundDyadicInto(negative, work, LEFT, groups(al), scale, 0, work, LEFT);
            return finishWords(target, work, LEFT);
        }
        readMagnitude(b, work, RIGHT);
        compact(work, RIGHT, bz);
        return divideFinite(target, work, al, bl, scale, negative);
    }

    private static int trailingZeros(Binary1280 value) {
        int group = 0;
        long top = value.getSignificandLong(0);
        long word;
        while ((word = finiteWord(value, top, group)) == 0) {
            group++;
        }
        return group * Long.SIZE + Long.numberOfTrailingZeros(word);
    }

    private static MutableBinary1280 divideFinite(MutableBinary1280 target, long[] work, int al, int bl,
            long scale, boolean negative) {
        int ratioExponent = al - bl;
        int ratioCompare = ratioExponent >= 0
                ? compareShifted(work, LEFT, al, RIGHT, bl, ratioExponent)
                : -compareShifted(work, RIGHT, bl, LEFT, al, -ratioExponent);
        long exponent = scale + ratioExponent - (ratioCompare < 0 ? 1 : 0);
        if (exponent > EMAX) {
            return special(target, negative, EXPONENT_MASK, false);
        }
        if (exponent < QMIN - 1L) {
            return special(target, negative, 0, false);
        }
        long quantum = Math.max(exponent - FRACTION_BITS, QMIN);
        int shift = Math.toIntExact(scale - quantum);
        if (shift < 0) {
            shiftLeft(work, RIGHT, WORDS, -shift);
            bl -= shift;
        }

        int numeratorShift = Math.max(shift, 0);
        int distance = al + numeratorShift - bl;
        int scratchDistance = distance == 0 && compareShifted(work, RIGHT, bl, LEFT, al, numeratorShift) >= 0
                ? -1 : distance;
        int divisorGroups = groups(bl);
        int capacity = DIVIDEND + UnsignedWords.divideLongWorkspace(bl, scratchDistance, true);
        int normalized = capacity - divisorGroups;
        int digitCapacity = UnsignedWords.divideDigitWorkspace(bl, scratchDistance, true);
        work = target.workspace(capacity, LEFT, RESULT);
        clear(work, RESULT, WORDS);
        long lowQuotient = UnsignedWords.divideInto(work, LEFT, al, numeratorShift,
                RIGHT, bl, DIVIDEND, normalized, RESULT, target.divisionWorkspace(digitCapacity));
        int residueBits = bitLength(work, DIVIDEND, divisorGroups);
        int half = -compareShifted(work, RIGHT, bl, DIVIDEND, residueBits, 1);
        packRoundedInto(negative, work, RESULT, quantum, half > 0 || half == 0 && (lowQuotient & 1) != 0);
        return finishWords(target, work, RESULT);
    }

    static MutableBinary1280 remainder(MutableBinary1280 a, MutableBinary1280 b, boolean nearest) {
        MutableBinary1280 result = MutableBinary1280.empty();
        remainderKernel(result, a, b, nearest);
        return result.finishTemporary();
    }

    static MutableBinary1280 remainderAssign(MutableBinary1280 target, MutableBinary1280 b, boolean nearest) {
        remainderKernel(target, target, b, nearest);
        return target;
    }

    private static MutableBinary1280 remainderKernel(MutableBinary1280 target, MutableBinary1280 a, MutableBinary1280 b, boolean nearest) {
        long ar = rawWord(a, 0), br = rawWord(b, 0);
        int ac = encodedExponent(ar), bc = encodedExponent(br);
        int ak = classify(a, ar, ac), bk = classify(b, br, bc);
        if (ak == NAN_VALUE || bk == NAN_VALUE || ak == INFINITY_VALUE || bk == ZERO_VALUE) {
            return special(target, false, EXPONENT_MASK, true);
        }
        if (ak == ZERO_VALUE || bk == INFINITY_VALUE) {
            return finishTop(target, a, ar, ar);
        }

        long aq = scaleExponent(ac), bq = scaleExponent(bc);
        int al = ac == 0 ? fractionBitLength(a, ar) : PRECISION;
        int bl = bc == 0 ? fractionBitLength(b, br) : PRECISION;
        long ae = aq + al - 1L, be = bq + bl - 1L;
        if (ae + (nearest ? 1 : 0) < be) {
            return finishTop(target, a, ar, ar);
        }
        long shift = aq - bq;
        boolean far = shift > PRECISION;
        int capacity = far ? (nearest ? MOD_DOUBLE + WORDS : MOD_DOUBLE) : DIVISOR + WORDS;
        long[] work = workspace(target, capacity);
        readMagnitude(a, work, LEFT);
        readMagnitude(b, work, RIGHT);
        if (nearest && ae + 1 == be) {
            if (remainderAtMostHalf(work, al, bl, shift)) {
                return finishTop(target, a, ar, ar);
            }
        }
        return remainderFinite(target, work, al, bl, aq, bq, shift, far, ar < 0, nearest);
    }

    static MutableBinary1280 remainderMixed(Binary<?> a, Binary<?> b, boolean nearest) {
        return remainderMixed(MutableBinary1280.empty(), a, b, nearest).finishTemporary();
    }

    static MutableBinary1280 remainderAssign(MutableBinary1280 target, Binary1280 b, boolean nearest) {
        return remainderMixed(target, target, b, nearest);
    }

    private static MutableBinary1280 remainderMixed(MutableBinary1280 target, Binary<?> a, Binary<?> b,
            boolean nearest) {
        long ar = nativeTop(a), br = nativeTop(b);
        int ac = encodedExponent(ar), bc = encodedExponent(br);
        int ak = classifyNative(a, ar, ac), bk = classifyNative(b, br, bc);
        if (ak == NAN_VALUE || bk == NAN_VALUE || ak == INFINITY_VALUE || bk == ZERO_VALUE) {
            return target.setCanonicalNaN();
        }
        if (ak == ZERO_VALUE || bk == INFINITY_VALUE) {
            return finishNative(target, a, ar);
        }
        long aq = scaleExponent(ac), bq = scaleExponent(bc);
        int al = nativeBits(a, ar, ac), bl = nativeBits(b, br, bc);
        long ae = aq + al - 1L, be = bq + bl - 1L;
        if (ae + (nearest ? 1 : 0) < be) {
            return finishNative(target, a, ar);
        }
        long shift = aq - bq;
        boolean far = shift > PRECISION;
        int capacity = far ? (nearest ? MOD_DOUBLE + WORDS : MOD_DOUBLE) : DIVISOR + WORDS;
        long[] work = workspace(target, capacity);
        readNativeMagnitude(a, work, LEFT);
        readNativeMagnitude(b, work, RIGHT);
        if (nearest && ae + 1 == be && remainderAtMostHalf(work, al, bl, shift)) {
            return finishNative(target, a, ar);
        }
        return remainderFinite(target, work, al, bl, aq, bq, shift, far, ar < 0, nearest);
    }

    private static boolean remainderAtMostHalf(long[] work, int al, int bl, long shift) {
        return shift + 1 >= 0
                ? compareShifted(work, RIGHT, bl, LEFT, al, Math.toIntExact(shift + 1)) >= 0
                : compareShifted(work, LEFT, al, RIGHT, bl, Math.toIntExact(-shift - 1)) <= 0;
    }

    private static MutableBinary1280 remainderFinite(MutableBinary1280 target, long[] work, int al, int bl,
            long aq, long bq, long shift, boolean far, boolean negative, boolean nearest) {
        if (shift < 0) {
            shiftLeft(work, RIGHT, WORDS, Math.toIntExact(-shift));
            bl = Math.toIntExact(bl - shift);
        }

        boolean odd;
        if (!far) {
            int numeratorShift = (int) Math.max(shift, 0);
            int capacity32 = UnsignedWords.divideDigitWorkspace(bl, al + numeratorShift - bl, false);
            long low = UnsignedWords.divideInto(work, LEFT, al, numeratorShift,
                    RIGHT, bl, DIVIDEND, DIVISOR, -1, target.divisionWorkspace(capacity32));
            odd = nearest && (low & 1) != 0;
        } else {
            int modulus = nearest ? MOD_DOUBLE : RIGHT;
            int modulusBits = bl + (nearest ? 1 : 0);
            if (nearest) {
                shiftInto(work, RIGHT, groups(bl), 1, modulus, groups(modulusBits));
            }
            int modulusGroups = groups(modulusBits);
            int capacity32 = UnsignedWords.divideDigitWorkspace(
                    modulusBits, Math.max(al, 2 * modulusBits) - modulusBits, false);
            reduceFar(work, al, modulus, modulusBits, modulusGroups, shift, target.divisionWorkspace(capacity32));
            odd = nearest && compareShifted(work, DIVIDEND, bitLength(work, DIVIDEND, modulusGroups),
                    RIGHT, bl, 0) >= 0;
            if (odd) {
                if (modulusGroups > groups(bl)) {
                    work[RIGHT + groups(bl)] = 0;
                }
                subtractInPlace(work, DIVIDEND, RIGHT, modulusGroups);
            }
        }
        int residue = DIVIDEND, residueGroups = groups(bl);
        if (nearest) {
            int rb = bitLength(work, residue, residueGroups);
            int half = -compareShifted(work, RIGHT, bl, residue, rb, 1);
            if (half > 0 || half == 0 && odd) {
                System.arraycopy(work, RIGHT, work, LEFT, residueGroups);
                subtractInPlace(work, LEFT, residue, residueGroups);
                residue = LEFT;
                negative = !negative;
            }
        }
        return finishDyadic(target, work, residue, residueGroups, Math.min(aq, bq), negative);
    }

    // Mirrors powerOfTwoMod followed by (A mod M) * factor mod M. LEFT stays live until the last reduction.
    private static void reduceFar(long[] work, int al, int modulus, int bits, int length, long shift, int[] digits) {
        work[MOD_PRODUCT] = 1;
        reduceMod(work, MOD_PRODUCT, 1, modulus, bits, digits);
        System.arraycopy(work, DIVIDEND, work, RESULT, length);
        if (bitLength(work, DIVIDEND, length) == 0) {
            return;
        }
        work[MOD_PRODUCT] = 2;
        reduceMod(work, MOD_PRODUCT, 2, modulus, bits, digits);
        System.arraycopy(work, DIVIDEND, work, MOD_FACTOR, length);
        while (shift != 0) {
            if ((shift & 1) != 0) {
                multiplyMod(work, RESULT, MOD_FACTOR, modulus, bits, length, digits);
                System.arraycopy(work, DIVIDEND, work, RESULT, length);
            }
            shift >>>= 1;
            if (shift != 0) {
                multiplyMod(work, MOD_FACTOR, MOD_FACTOR, modulus, bits, length, digits);
                System.arraycopy(work, DIVIDEND, work, MOD_FACTOR, length);
            }
        }
        reduceMod(work, LEFT, al, modulus, bits, digits);
        System.arraycopy(work, DIVIDEND, work, MOD_FACTOR, length);
        multiplyMod(work, MOD_FACTOR, RESULT, modulus, bits, length, digits);
    }

    private static void multiplyMod(long[] work, int a, int b, int modulus, int bits, int length, int[] digits) {
        int al = groups(bitLength(work, a, length));
        int bl = a == b ? al : groups(bitLength(work, b, length));
        if (al == 0 || bl == 0) {
            clear(work, DIVIDEND, length);
            return;
        }
        int count = multiplyInto(work, a, al, b, bl, MOD_PRODUCT);
        reduceMod(work, MOD_PRODUCT, bitLength(work, MOD_PRODUCT, count), modulus, bits, digits);
    }

    private static void reduceMod(long[] work, int source, int length, int modulus, int bits, int[] digits) {
        UnsignedWords.divideInto(work, source, length, 0, modulus, bits, DIVIDEND, DIVISOR, -1, digits);
    }

    static MutableBinary1280 sqrt(MutableBinary1280 value) {
        MutableBinary1280 result = MutableBinary1280.empty();
        sqrtKernel(result, value);
        return result.finishTemporary();
    }

    static MutableBinary1280 sqrtAssign(MutableBinary1280 target) {
        sqrtKernel(target, target);
        return target;
    }

    static MutableBinary1280 sign(MutableBinary1280 value, boolean absolute) {
        MutableBinary1280 result = MutableBinary1280.empty();
        signKernel(result, value, absolute);
        return result;
    }

    static MutableBinary1280 signAssign(MutableBinary1280 target, boolean absolute) {
        signKernel(target, target, absolute);
        return target;
    }

    private static MutableBinary1280 signKernel(MutableBinary1280 target, MutableBinary1280 value, boolean absolute) {
        long top = rawWord(value, 0);
        if (encodedExponent(top) == EXPONENT_MASK && !emptyFraction(value, top)) {
            return special(target, false, EXPONENT_MASK, true);
        }
        return finishTop(target, value, top, absolute ? top & Long.MAX_VALUE : top ^ Long.MIN_VALUE);
    }

    static MutableBinary1280 scalb(MutableBinary1280 value, long factor) {
        MutableBinary1280 result = MutableBinary1280.empty();
        scalbKernel(result, value, factor);
        return result.finishTemporary();
    }

    static MutableBinary1280 scalb(Binary1280 value, long factor) {
        MutableBinary1280 target = MutableBinary1280.empty();
        long top = value.getRawLong(0);
        int encoded = encodedExponent(top);
        if (value.isNaN()) {
            return target.setCanonicalNaN();
        }
        if (factor == 0 || encoded == EXPONENT_MASK || value.isZero()) {
            return target.writeFrom(value, top);
        }
        long scale = scaleExponent(encoded);
        long exponent = scale + (encoded != 0 ? PRECISION : Binary1280Encoding.fractionBitLength(value, top)) - 1L;
        if (factor > EMAX - exponent) {
            return special(target, top < 0, EXPONENT_MASK, false);
        }
        if (factor < QMIN - 1L - exponent) {
            return special(target, top < 0, 0, false);
        }
        if (encoded != 0 && factor >= EMIN - exponent) {
            return target.writeFrom(value, top + (factor << TOP_FRACTION_BITS));
        }
        long[] work = workspace(target, 2 * WORDS);
        readMagnitude(value, work, 0);
        roundDyadicInto(top < 0, work, 0, WORDS, scale + factor, 0, work, WORDS);
        return finishWords(target, work, WORDS).finishTemporary();
    }

    static MutableBinary1280 scalbAssign(MutableBinary1280 target, long factor) {
        scalbKernel(target, target, factor);
        return target;
    }

    private static MutableBinary1280 scalbKernel(MutableBinary1280 target, MutableBinary1280 value, long factor) {
        long top = rawWord(value, 0);
        int encoded = encodedExponent(top);
        if (encoded == EXPONENT_MASK && !emptyFraction(value, top)) {
            return special(target, false, EXPONENT_MASK, true);
        }
        if (factor == 0 || encoded == EXPONENT_MASK || encoded == 0 && emptyFraction(value, top)) {
            return finishTop(target, value, top, top);
        }
        long scale = scaleExponent(encoded);
        long exponent = encoded != 0 ? encoded - (long) BIAS : scale + fractionBitLength(value, top) - 1L;
        // Compare before adding an arbitrary long factor.
        if (factor > EMAX - exponent) {
            return special(target, top < 0, EXPONENT_MASK, false);
        }
        if (factor < QMIN - 1L - exponent) {
            return special(target, top < 0, 0, false);
        }
        if (encoded != 0 && factor >= EMIN - exponent) {
            return finishTop(target, value, top, top + (factor << TOP_FRACTION_BITS));
        }
        long[] work = workspace(target, 2 * WORDS);
        readMagnitude(value, work, 0);
        roundDyadicInto(top < 0, work, 0, WORDS, scale + factor, 0, work, WORDS);
        return finishWords(target, work, WORDS);
    }

    private static int fractionBitLength(MutableBinary1280 value, long top) {
        int bits = WORDS * Long.SIZE;
        long word = top & FRACTION_MASK;
        for (int i = 1; word == 0 && i < WORDS; i++) {
            word = rawWord(value, i);
            bits -= Long.SIZE;
        }
        return bits - Long.numberOfLeadingZeros(word);
    }

    static MutableBinary1280 ulp(MutableBinary1280 value) {
        MutableBinary1280 result = MutableBinary1280.empty();
        ulpKernel(result, value);
        return result;
    }

    private static MutableBinary1280 ulpKernel(MutableBinary1280 target, MutableBinary1280 value) {
        long top = rawWord(value, 0);
        int encoded = encodedExponent(top);
        if (encoded == EXPONENT_MASK) {
            return special(target, false, EXPONENT_MASK, !emptyFraction(value, top));
        }
        long scale = scaleExponent(encoded);
        if (scale >= EMIN) {
            return finishTop3(target, (scale + BIAS) << TOP_FRACTION_BITS, 0, 0);
        }
        int offset = (int) (scale - QMIN);
        return finishSparse(target, 0, WORDS - 1 - (offset >>> 6), 1L << offset);
    }

    static MutableBinary1280 step(MutableBinary1280 value, boolean up) {
        MutableBinary1280 result = MutableBinary1280.empty();
        stepKernel(result, value, up);
        return result;
    }

    static MutableBinary1280 stepAssign(MutableBinary1280 target, boolean up) {
        stepKernel(target, target, up);
        return target;
    }

    private static MutableBinary1280 stepKernel(MutableBinary1280 target, MutableBinary1280 value, boolean up) {
        long top = rawWord(value, 0);
        int encoded = encodedExponent(top);
        boolean increment = up != (top < 0);
        if (encoded == EXPONENT_MASK) {
            if (!emptyFraction(value, top)) {
                return special(target, false, EXPONENT_MASK, true);
            }
            if (increment) {
                return finishTop(target, value, top, top);
            }
        } else if (encoded == 0 && emptyFraction(value, top)) {
            return finishSparse(target, up ? 0 : Long.MIN_VALUE, WORDS - 1, 1);
        }

        long delta = increment ? 1 : -1;
        long rolled = increment ? 0 : -1;
        int index = WORDS - 1;
        long changed = rawWord(value, index) + delta;
        while (changed == rolled && index > 0) {
            changed = rawWord(value, --index) + delta;
        }
        if (target == value) {
            target.setRawWord(index, changed);
            for (int i = index + 1; i < WORDS; i++) {
                target.setRawWord(i, rolled);
            }
            return target;
        }
        return finishWords(target, steppedWord(value, 0, index, changed, rolled),
                steppedWord(value, 1, index, changed, rolled), steppedWord(value, 2, index, changed, rolled),
                steppedWord(value, 3, index, changed, rolled), steppedWord(value, 4, index, changed, rolled),
                steppedWord(value, 5, index, changed, rolled), steppedWord(value, 6, index, changed, rolled),
                steppedWord(value, 7, index, changed, rolled), steppedWord(value, 8, index, changed, rolled),
                steppedWord(value, 9, index, changed, rolled), steppedWord(value, 10, index, changed, rolled),
                steppedWord(value, 11, index, changed, rolled), steppedWord(value, 12, index, changed, rolled),
                steppedWord(value, 13, index, changed, rolled), steppedWord(value, 14, index, changed, rolled),
                steppedWord(value, 15, index, changed, rolled), steppedWord(value, 16, index, changed, rolled),
                steppedWord(value, 17, index, changed, rolled), steppedWord(value, 18, index, changed, rolled),
                steppedWord(value, 19, index, changed, rolled));
    }

    private static long steppedWord(MutableBinary1280 value, int group, int changedIndex, long changed, long rolled) {
        return group < changedIndex ? rawWord(value, group) : group == changedIndex ? changed : rolled;
    }

    private static MutableBinary1280 finishSparse(MutableBinary1280 target, long sign, int index, long word) {
        return finishPair(target, sign, index, word, 0);
    }

    private static MutableBinary1280 finishPair(MutableBinary1280 target, long sign, int index, long low, long high) {
        return finishWords(target, sign | pairWord(0, index, low, high),
                pairWord(1, index, low, high), pairWord(2, index, low, high), pairWord(3, index, low, high),
                pairWord(4, index, low, high), pairWord(5, index, low, high), pairWord(6, index, low, high),
                pairWord(7, index, low, high), pairWord(8, index, low, high), pairWord(9, index, low, high),
                pairWord(10, index, low, high), pairWord(11, index, low, high), pairWord(12, index, low, high),
                pairWord(13, index, low, high), pairWord(14, index, low, high), pairWord(15, index, low, high),
                pairWord(16, index, low, high), pairWord(17, index, low, high), pairWord(18, index, low, high),
                pairWord(19, index, low, high));
    }

    private static long pairWord(int group, int index, long low, long high) {
        return group == index ? low : group == index - 1 ? high : 0;
    }

    private static int encodedExponent(long top) {
        return (int) ((top >>> TOP_FRACTION_BITS) & EXPONENT_MASK);
    }

    private static MutableBinary1280 sqrtKernel(MutableBinary1280 target, MutableBinary1280 value) {
        long top = rawWord(value, 0);
        boolean negative = top < 0;
        int encoded = encodedExponent(top);
        int kind = classify(value, top, encoded);
        if (kind == NAN_VALUE || negative && kind != ZERO_VALUE) {
            return special(target, false, EXPONENT_MASK, true);
        }
        if (kind == ZERO_VALUE || kind == INFINITY_VALUE) {
            return finishTop(target, value, top, top);
        }

        long[] work = workspace(target, 4 * WORDS);
        readMagnitude(value, work, 0);
        return sqrtFinite(target, work, scaleExponent(encoded));
    }

    static MutableBinary1280 sqrt(Binary1280 value) {
        MutableBinary1280 target = MutableBinary1280.empty();
        boolean zero = value.isZero();
        if (value.isNaN() || value.signBit() && !zero) {
            return target.setCanonicalNaN();
        }
        if (zero || value.isInfinite()) {
            return target.writeFrom(value, value.getRawLong(0));
        }
        long[] work = workspace(target, 4 * WORDS);
        readMagnitude(value, work, 0);
        return sqrtFinite(target, work, value.scaleExponent()).finishTemporary();
    }

    private static MutableBinary1280 sqrtFinite(MutableBinary1280 target, long[] work, long scale) {
        int length = bitLength(work, 0, WORDS);
        long exponent = scale + length - 1L;
        long quantum = Math.floorDiv(exponent, 2) - FRACTION_BITS;
        int shift = Math.toIntExact(scale - 2 * quantum);
        int root = WORDS;
        int residue = 2 * WORDS;
        int trial = 3 * WORDS;
        clear(work, root, WORDS);
        clear(work, residue, WORDS);
        clear(work, trial, WORDS);
        for (int pair = PRECISION - 1; pair >= 0; pair--) {
            int bit = pair * 2;
            long next = (rangeWord(work, 0, WORDS, bit / Long.SIZE, -shift) >>> (bit & 63)) & 3;
            shiftLeftSmall(work, residue, 2);
            shiftIntoSmall(work, root, trial, 2);
            work[residue] |= next;
            work[trial] |= 1;
            boolean accepted = compare(work, residue, trial, WORDS) >= 0;
            if (accepted) {
                subtractInPlace(work, residue, trial, WORDS);
            }
            shiftLeftSmall(work, root, 1);
            work[root] |= accepted ? 1 : 0;
        }
        // If N = S^2 + R, it exceeds the midpoint square exactly when R > S.
        packRoundedInto(false, work, root, quantum, compare(work, residue, root, WORDS) > 0);
        return finishWords(target, work, root);
    }

    private static long rawWord(MutableBinary1280 value, int index) {
        return value.getRawLong(index);
    }

    private static long rangeWord(long[] words, int offset, int length, int index, int distance) {
        int group = index + (distance >> 6), bits = distance & 63;
        long low = group < 0 || group >= length ? 0 : words[offset + group];
        if (bits == 0) {
            return low;
        }
        long high = group + 1 < 0 || group + 1 >= length ? 0 : words[offset + group + 1];
        return (low >>> bits) | (high << (Long.SIZE - bits));
    }

    private static int compare(long[] words, int a, int b, int length) {
        for (int i = length - 1; i >= 0; i--) {
            int order = Long.compareUnsigned(words[a + i], words[b + i]);
            if (order != 0) {
                return order;
            }
        }
        return 0;
    }

    private static void clear(long[] words, int offset, int length) {
        for (int i = 0; i < length; i++) {
            words[offset + i] = 0;
        }
    }

    private static void shiftLeft(long[] words, int offset, int length, int shift) {
        for (int i = length - 1; i >= 0; i--) {
            words[offset + i] = rangeWord(words, offset, length, i, -shift);
        }
    }

    private static void shiftLeftSmall(long[] words, int offset, int shift) {
        long carry = 0;
        for (int i = 0; i < WORDS; i++) {
            long current = words[offset + i];
            words[offset + i] = (current << shift) | carry;
            carry = current >>> (Long.SIZE - shift);
        }
    }

    private static void shiftInto(
            long[] words, int source, int length, int shift, int destination, int destinationLength) {
        for (int i = destinationLength - 1; i >= 0; i--) {
            words[destination + i] = rangeWord(words, source, length, i, -shift);
        }
    }

    private static void shiftIntoSmall(long[] words, int source, int destination, int shift) {
        long carry = 0;
        for (int i = 0; i < WORDS; i++) {
            long current = words[source + i];
            words[destination + i] = (current << shift) | carry;
            carry = current >>> (Long.SIZE - shift);
        }
    }

    private static void subtractInPlace(long[] words, int target, int source, int length) {
        long borrow = 0;
        for (int i = 0; i < length; i++) {
            long x = words[target + i], y = words[source + i];
            long difference = x - y;
            words[target + i] = difference - borrow;
            borrow = Long.compareUnsigned(x, y) < 0
                    || Long.compareUnsigned(difference, borrow) < 0 ? 1 : 0;
        }
    }

}
