package love.crysh.long2.integrals.int128;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;
import java.util.Random;

import love.crysh.long2.integrals.Int128;

final class Int128TestSupport {
    static final BigInteger ONE = BigInteger.ONE;
    static final BigInteger MODULUS = ONE.shiftLeft(128);
    static final BigInteger MINIMUM = ONE.shiftLeft(127).negate();
    static final BigInteger MAXIMUM = ONE.shiftLeft(127).subtract(ONE);

    private Int128TestSupport() {
    }

    static BigInteger wrap(BigInteger value) {
        BigInteger raw = value.mod(MODULUS);
        return raw.testBit(127) ? raw.subtract(MODULUS) : raw;
    }

    static Int128 from(BigInteger value) {
        byte[] bytes = new byte[16];
        BigInteger raw = value.mod(MODULUS);
        for (int index = 0; index < bytes.length; index++) {
            bytes[15 - index] = raw.shiftRight(index * 8).byteValue();
        }
        return Int128.of(bytes);
    }

    static BigInteger number(Int128 value) {
        return new BigInteger(value.toBytes());
    }

    static void assertNumber(BigInteger expected, Int128 actual) {
        assertEquals(wrap(expected), number(actual));
    }

    static Int128 random(Random random) {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Int128.of(bytes);
    }
}
