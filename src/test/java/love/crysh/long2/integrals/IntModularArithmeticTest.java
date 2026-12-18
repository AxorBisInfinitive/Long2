package love.crysh.long2.integrals;

import static java.math.BigInteger.ONE;
import static java.math.BigInteger.TWO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.util.interfaces.IntegralMath;

class IntModularArithmeticTest {
    @Test
    void checksAllFourWidthsAgainstExactSignedArithmetic() {
        verifyWidth(128, Int128::parseInt);
        verifyWidth(256, Int256::parseInt);
        verifyWidth(512, Int512::parseInt);
        verifyWidth(1024, Int1024::parseInt);
    }

    @Test
    void checksBothSidesOfTheFixedTenWordReductionWindow() {
        BigInteger p = ONE.shiftLeft(615);
        BigInteger modulus = p.add(ONE);
        BigInteger[] left = { p.shiftRight(1), p, p.shiftLeft(1).subtract(ONE), p.shiftLeft(1) };
        BigInteger[] right = { p, p, left[2], left[3] };
        BigInteger[] expected = { p.shiftRight(1).add(ONE), ONE, BigInteger.valueOf(9), BigInteger.valueOf(4) };
        for (int i = 0; i < left.length; i++) {
            assertEquals(1230 + i, left[i].multiply(right[i]).bitLength());
            var actual = Int1024.parseInt(left[i].toString())
                    .multiplyMod(Int1024.parseInt(right[i].toString()), Int1024.parseInt(modulus.toString()));
            assertEquals(expected[i], integer(actual));
        }
    }

    private static <T extends Integral<T> & IntegralMath<T>> void verifyWidth(int width, Function<String, T> parse) {
        BigInteger max = ONE.shiftLeft(width - 1).subtract(ONE), min = max.add(ONE).negate();
        BigInteger three = BigInteger.valueOf(3), five = BigInteger.valueOf(5);
        check(parse, min, TWO, three);
        check(parse, max.subtract(ONE), max.subtract(ONE), max);
        check(parse, min, min, max.subtract(ONE));
        check(parse, min, min, three);
        check(parse, BigInteger.valueOf(-7), three, five);
        check(parse, BigInteger.valueOf(-10), three, five);
        for (int a : new int[] { -4, -3, -2, 0, 2, 3, 4 }) {
            for (int b : new int[] { -2, -1, 0, 1, 2 }) {
                check(parse, BigInteger.valueOf(a), BigInteger.valueOf(b), three);
            }
        }

        for (int bit = 1; bit <= width - 2; bit++) {
            if (bit > 2 && bit != width - 2 && bit % 64 != 63 && bit % 64 > 1
                    && bit != 30 && bit != 31 && bit != 32) {
                continue;
            }
            BigInteger power = ONE.shiftLeft(bit);
            for (BigInteger modulus : new BigInteger[] { power.subtract(ONE), power, power.add(ONE) }) {
                check(parse, min, max, modulus);
                check(parse, power.negate(), max.subtract(ONE), modulus);
            }
        }

        Random random = new Random(0x1830c53L + width);
        for (int i = 0; i < 180; i++) {
            BigInteger a = new BigInteger(i % 3 == 0 ? width - 1 : random.nextInt(width), random);
            BigInteger b = new BigInteger(i % 3 == 1 ? width - 1 : random.nextInt(width), random);
            if ((i & 1) != 0) {
                a = a.negate();
            }
            if ((i & 2) != 0) {
                b = b.negate();
            }
            int bits = switch (i % 3) {
                case 0 -> width - 1;
                case 1 -> random.nextInt(2, 66);
                default -> random.nextInt(2, width);
            };
            BigInteger modulus = new BigInteger(bits, random).setBit(bits - 1);
            check(parse, a, b, modulus);
        }

        T zero = parse.apply("0"), one = parse.apply("1"), negative = parse.apply("-1");
        T minimum = parse.apply(min.toString());
        assertThrows(NullPointerException.class, () -> zero.mod(null));
        assertThrows(NullPointerException.class, () -> zero.multiplyMod(null, one));
        assertThrows(NullPointerException.class, () -> one.multiplyMod(null, zero));
        assertThrows(NullPointerException.class, () -> zero.multiplyMod(one, null));
        for (T modulus : List.of(zero, negative, minimum)) {
            assertThrows(ArithmeticException.class, () -> zero.mod(modulus));
            assertThrows(ArithmeticException.class, () -> zero.multiplyMod(one, modulus));
        }
        check(parse, min, max, ONE);
    }

    private static <T extends Integral<T> & IntegralMath<T>> void check(Function<String, T> parse,
            BigInteger left, BigInteger right, BigInteger modulus) {
        T a = parse.apply(left.toString()), b = parse.apply(right.toString()), m = parse.apply(modulus.toString());
        BigInteger exactA = integer(a), exactB = integer(b), exactM = integer(m);
        T residue = a.mod(m), product = a.multiplyMod(b, m);
        assertEquals(exactA.mod(exactM), integer(residue));
        assertEquals(exactA.multiply(exactB).mod(exactM), integer(product));
        assertTrue(residue.signum() >= 0 && residue.compareTo(m) < 0);
        assertTrue(product.signum() >= 0 && product.compareTo(m) < 0);
        assertEquals(product, b.multiplyMod(a, m));
        assertEquals(residue, a.multiplyMod(parse.apply(ONE.toString()), m));
    }

    private static BigInteger integer(Integral<?> value) {
        return new BigInteger(value.toBytes());
    }
}
