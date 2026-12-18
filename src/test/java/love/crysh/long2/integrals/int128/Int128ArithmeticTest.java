package love.crysh.long2.integrals.int128;

import static love.crysh.long2.integrals.int128.Int128TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;

import org.junit.jupiter.api.Test;

import love.crysh.long2.integrals.Int128;

class Int128ArithmeticTest {
    @Test
    void wrapsArithmeticAt128Bits() {
        assertEquals(Int128.MIN_VALUE, Int128.MAX_VALUE.successor());
        assertEquals(Int128.MAX_VALUE, Int128.MIN_VALUE.subtract(Int128.ONE));
        assertEquals(Int128.MIN_VALUE, Int128.MIN_VALUE.negate());
        assertEquals(Int128.MIN_VALUE, Int128.MIN_VALUE.multiply(Int128.of(-1)));
        assertEquals(Int128.ZERO, Int128.MIN_VALUE.multiply(Int128.of(2)));
        assertEquals(Int128.of(0, Long.MIN_VALUE), Int128.of(0, Long.MAX_VALUE).successor());

        Random random = new Random(0x128ADD5B7L);
        for (int iteration = 0; iteration < 2_000; iteration++) {
            Int128 a = random(random), b = random(random);
            var aNumber = number(a);
            var bNumber = number(b);
            assertNumber(aNumber.add(bNumber), a.add(b));
            assertNumber(aNumber.subtract(bNumber), a.subtract(b));
            assertNumber(aNumber.multiply(bNumber), a.multiply(b));
            assertNumber(aNumber.negate(), a.negate());
            assertEquals(Integer.signum(aNumber.compareTo(bNumber)), Integer.signum(a.compareTo(b)));
        }
    }

    @Test
    void appliesBitwiseOperationsAndShiftsAcrossWordBoundary() {
        Random random = new Random(0x128B175L);
        for (int iteration = 0; iteration < 1_000; iteration++) {
            Int128 a = random(random), b = random(random);
            var aNumber = number(a);
            var bNumber = number(b);
            assertNumber(aNumber.and(bNumber), a.and(b));
            assertNumber(aNumber.or(bNumber), a.or(b));
            assertNumber(aNumber.xor(bNumber), a.xor(b));
            assertNumber(aNumber.not(), a.not());

            int shift = random.nextInt();
            int distance = (int) (Math.abs((long) shift) % 128);
            var expected = shift > 0
                    ? aNumber.shiftLeft(distance)
                    : aNumber.shiftRight(distance);
            assertNumber(expected, a.shift(shift));
        }

        assertEquals(Int128.ONE, Int128.ONE.shift(128));
        assertEquals(Int128.ONE, Int128.ONE.shift(-128));
        assertEquals(Int128.of(1, 0), Int128.ONE.shift(64));
        assertEquals(Int128.of(0, Long.MIN_VALUE), Int128.ONE.shift(63));
        assertEquals(Int128.of(-1), Int128.of(-1).shift(Integer.MIN_VALUE));
        assertEquals(Int128.MIN_VALUE, Int128.ONE.shift(Integer.MAX_VALUE));
        assertEquals(Int128.MIN_VALUE, Int128.ONE.shift(127));
        assertEquals(Int128.of(-1), Int128.MIN_VALUE.shift(-127));
    }

    @Test
    void reportsBitPropertiesAndValidatesIndexes() {
        assertEquals(0, Int128.ZERO.bitLength());
        assertEquals(0, Int128.of(-1).bitLength());
        assertEquals(127, Int128.MIN_VALUE.bitLength());
        assertEquals(127, Int128.MAX_VALUE.bitLength());
        assertEquals(128, Int128.of(-1).bitCount());
        assertEquals(1, Int128.MIN_VALUE.bitCount());
        assertEquals(127, Int128.MAX_VALUE.bitCount());
        assertEquals(-1, Int128.of(-1).signum());
        assertEquals(0, Int128.ZERO.signum());
        assertEquals(1, Int128.ONE.signum());
        assertTrue(Int128.MIN_VALUE.testBit(127));
        assertTrue(Int128.ONE.testBit(0));
        assertFalse(Int128.ONE.testBit(127));
        assertThrows(IndexOutOfBoundsException.class, () -> Int128.ZERO.getLong(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> Int128.ZERO.getLong(2));
        assertThrows(IndexOutOfBoundsException.class, () -> Int128.ZERO.testBit(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> Int128.ZERO.testBit(128));
    }
}
