package love.crysh.long2.integrals;

import java.util.Objects;

import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.binaries.internal.UnsignedWords;

final class IntModular {
    private IntModular() {
    }

    static void requirePositiveModulus(Integral<?> modulus) {
        Objects.requireNonNull(modulus, "modulus");
        if (modulus.signum() <= 0) {
            throw new ArithmeticException("modulus must be positive");
        }
    }

    /** 调用方保证模数为正。结果为规范化的小端无符号幅值。 */
    static long[] mod(Integral<?> value, Integral<?> modulus) {
        boolean negative = value.isNegative();
        return reduce(magnitude(value, negative), magnitude(modulus, false), negative);
    }

    /** 保留完整乘积；调用方保证模数为正。 */
    static long[] multiplyMod(Integral<?> a, Integral<?> b, Integral<?> modulus) {
        boolean aNegative = a.isNegative(), bNegative = b.isNegative();
        long[] product = UnsignedWords.multiply(magnitude(a, aNegative), magnitude(b, bNegative));
        return reduce(product, magnitude(modulus, false), aNegative ^ bNegative);
    }

    private static long[] reduce(long[] numerator, long[] modulus, boolean negative) {
        long[] remainder = UnsignedWords.remainder(numerator, modulus);
        return negative && remainder.length != 0 ? UnsignedWords.subtract(modulus, remainder) : remainder;
    }

    private static long[] magnitude(Integral<?> value, boolean negative) {
        int groups = value.format().bitWidth() / 64;
        long[] words = new long[groups];
        for (int index = 0; index < groups; index++) {
            words[index] = value.getLong(groups - 1 - index);
        }
        if (negative) {
            IntWords.negateInPlace(words);
        }
        return UnsignedWords.trim(words);
    }

    /** 将余数高位补零，恢复公开工厂要求的固定大端分组。 */
    static long[] toBigEndian(long[] remainder, int groups) {
        long[] words = new long[groups];
        for (int index = 0; index < remainder.length; index++) {
            words[groups - 1 - index] = remainder[index];
        }
        return words;
    }
}
