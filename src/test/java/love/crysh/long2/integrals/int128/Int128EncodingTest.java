package love.crysh.long2.integrals.int128;

import static love.crysh.long2.integrals.int128.Int128TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.Random;

import org.junit.jupiter.api.Test;

import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.integrals.Int128;
import love.crysh.long2.integrals.Int256;
import love.crysh.long2.integrals.Int512;

class Int128EncodingTest {
    @Test
    void encodesAll128BitsInBigEndianOrderAndCopiesArrays() {
        assertEquals(128, Int128.FORMAT.bitWidth());
        assertEquals(new BigInteger("-170141183460469231731687303715884105728"), number(Int128.MIN_VALUE));
        assertEquals(MAXIMUM, number(Int128.MAX_VALUE));
        assertEquals("0x00000000000000000000000000000001", Int128.ONE.toHexString());
        assertEquals("0xffffffffffffffffffffffffffffffff", Int128.of(-1).toHexString());

        byte[] bytes = Int128.of(0x0123456789abcdefL, 0xfedcba9876543210L).toBytes();
        assertEquals(16, bytes.length);
        assertEquals(Int128.of(0x0123456789abcdefL, 0xfedcba9876543210L), Int128.of(bytes));
        bytes[0] = 0;
        assertNotEquals(Int128.of(0, 0xfedcba9876543210L), Int128.of(0x0123456789abcdefL,
                0xfedcba9876543210L));

        long[] words = {1, 2};
        Int128 value = Int128.of(words);
        words[0] = 7;
        assertEquals(Int128.of(1, 2), value);
        assertThrows(IllegalArgumentException.class, () -> Int128.of(new long[1]));
        assertThrows(IllegalArgumentException.class, () -> Int128.of(new byte[15]));
        assertThrows(NullPointerException.class, () -> Int128.of((long[]) null));
        assertThrows(NullPointerException.class, () -> Int128.of((byte[]) null));
    }

    @Test
    void decimalAndHexTextRoundTripAndWrap() {
        Random random = new Random(0x128DEC1L);
        for (int iteration = 0; iteration < 1_000; iteration++) {
            Int128 value = random(random);
            assertEquals(value, Int128.parseInt(value.toString()));
            assertEquals(value, Int128.parseHexInt(value.toHexString()));
            assertTrue(Int128.isValid(value.toString()));
            assertTrue(Int128.isHexValid(value.toHexString()));
        }

        assertEquals(Int128.MIN_VALUE, Int128.parseInt(MAXIMUM.add(ONE).toString()));
        assertEquals(Int128.MAX_VALUE, Int128.parseInt(MINIMUM.subtract(ONE).toString()));
        assertEquals(Int128.ONE, Int128.parseInt("+0001"));
        assertEquals(Int128.ZERO, Int128.parseInt("-0"));
        assertEquals(Int128.ONE, Int128.parseHexInt("0x1"));
        assertEquals(Int128.ZERO, Int128.parseHexInt("0x1" + "0".repeat(32)));
        assertEquals(Int128.of(-1), Int128.parseHexInt("0x" + "f".repeat(64)));
        assertFalse(Int128.isValid(null));
        assertFalse(Int128.isValid(" 1"));
        assertFalse(Int128.isHexValid(null));
        assertFalse(Int128.isHexValid("0xA"));
        assertThrows(NumberFormatException.class, () -> Int128.parseInt(null));
        assertThrows(NullPointerException.class, () -> Int128.parseHexInt(null));
    }

    @Test
    void convertsBetweenIntWidthsWithSignExtensionAndTruncation() {
        Integral<?>[] sources = {
                Int128.MIN_VALUE, Int128.MAX_VALUE, Int128.of(-1),
                Int256.MIN_VALUE, Int256.MAX_VALUE, Int256.of(-1),
                Int512.MIN_VALUE, Int512.MAX_VALUE, Int512.of(-1)
        };
        for (Integral<?> source : sources) {
            Int128 actual = Int128.of(source);
            assertEquals(wrap(number(source)), number(actual));
        }
        assertSame(Int128.ONE, Int128.of(Int128.ONE));
        assertEquals(Int128.of(-1), Int128.of(-1L));
        assertEquals(Int128.of(0, Long.MIN_VALUE), Int128.of(0x1.0p63));
        assertEquals(Int128.MIN_VALUE, Int128.of(-0x1.0p127));
        assertEquals(Int128.MAX_VALUE, Int128.of(0x1.0p127));
    }

    private static BigInteger number(Integral<?> value) {
        return new BigInteger(value.toBytes());
    }
}
