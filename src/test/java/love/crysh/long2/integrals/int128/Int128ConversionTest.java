package love.crysh.long2.integrals.int128;

import static love.crysh.long2.integrals.int128.Int128TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Random;

import org.junit.jupiter.api.Test;

import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.integrals.Int128;

class Int128ConversionTest {
    @Test
    void truncatesAndClampsPrimitiveFloatingValues() {
        double[] values = {
                0, -0.0, 0.5, -0.5, 1.999, -1.999,
                Math.nextDown(0x1.0p127), 0x1.0p127, -0x1.0p127,
                Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN,
                Double.MAX_VALUE, -Double.MAX_VALUE
        };
        for (double value : values) {
            assertEquals(referenceDouble(value), Int128.of(value), Double.toHexString(value));
        }
        assertEquals(Int128.ZERO, Int128.of(Float.NaN));
        assertEquals(Int128.of(-1), Int128.of(-1.75f));
    }

    @Test
    void roundsFullIntegerDirectlyToFloatAndDouble() {
        Random random = new Random(0x128F10A7L);
        for (int iteration = 0; iteration < 2_000; iteration++) {
            Int128 value = random(random);
            BigInteger number = number(value);
            assertEquals(Float.floatToRawIntBits(number.floatValue()),
                    Float.floatToRawIntBits(value.toFloat()));
            assertEquals(Double.doubleToRawLongBits(number.doubleValue()),
                    Double.doubleToRawLongBits(value.toDouble()));
        }
    }

    @Test
    void convertsBinaryExactlyThenTruncatesOrFloorsAsRequested() {
        Binary1280[] sources = {
                Binary1280.ZERO,
                Binary1280.NEGATIVE_ZERO,
                Binary1280.of("1.75"),
                Binary1280.of("-1.75"),
                Binary1280.of("0.5"),
                Binary1280.of("-0.5"),
                Binary1280.of("1"),
                Binary1280.of("-1"),
                Binary1280.scalb(Binary1280.ONE, 127),
                Binary1280.scalb(Binary1280.ONE.negate(), 127),
                Binary1280.POSITIVE_INFINITY,
                Binary1280.NEGATIVE_INFINITY,
                Binary1280.NaN,
                Binary1280.MIN_VALUE,
                Binary1280.MIN_VALUE.negate()
        };
        Int128[] truncated = {
                Int128.ZERO, Int128.ZERO, Int128.ONE, Int128.of(-1), Int128.ZERO,
                Int128.ZERO, Int128.ONE, Int128.of(-1), Int128.MAX_VALUE,
                Int128.MIN_VALUE, Int128.MAX_VALUE, Int128.MIN_VALUE, Int128.ZERO,
                Int128.ZERO, Int128.ZERO
        };
        Int128[] floored = {
                Int128.ZERO, Int128.ZERO, Int128.ONE, Int128.of(-2), Int128.ZERO,
                Int128.of(-1), Int128.ONE, Int128.of(-1), Int128.MAX_VALUE,
                Int128.MIN_VALUE, Int128.MAX_VALUE, Int128.MIN_VALUE, Int128.ZERO,
                Int128.ZERO, Int128.of(-1)
        };
        for (int index = 0; index < sources.length; index++) {
            assertEquals(truncated[index], Int128.of(sources[index]), "truncated index " + index);
            assertEquals(floored[index], Int128.ofFloor(sources[index]), "floored index " + index);
        }
    }

    @Test
    void roundTripsEveryInt128ValueThroughBinary1280Exactly() {
        Random random = new Random(0x128B1A2L);
        for (int iteration = 0; iteration < 1_000; iteration++) {
            Int128 value = random(random);
            assertEquals(value, Int128.of(Binary1280.of(value)));
        }
        for (Int128 value : new Int128[] {Int128.MIN_VALUE, Int128.MAX_VALUE, Int128.ZERO,
                Int128.of(-1), Int128.ONE, Int128.of(0, Long.MIN_VALUE), Int128.of(1, 0)}) {
            assertEquals(value, Int128.of(Binary1280.of(value)));
        }
    }

    @Test
    void floorsPrimitiveDoubleInputsTowardNegativeInfinity() {
        assertEquals(Int128.of(-2), Int128.ofFloor(-1.5));
        assertEquals(Int128.of(-1), Int128.ofFloor(-1.0));
        assertEquals(Int128.of(-1), Int128.ofFloor(-0.5));
        assertEquals(Int128.ZERO, Int128.ofFloor(0.5));
        assertEquals(Int128.MAX_VALUE, Int128.ofFloor(Double.POSITIVE_INFINITY));
        assertEquals(Int128.MIN_VALUE, Int128.ofFloor(Double.NEGATIVE_INFINITY));
        assertEquals(Int128.ZERO, Int128.ofFloor(Double.NaN));
    }

    private static Int128 referenceDouble(double value) {
        if (Double.isNaN(value)) {
            return Int128.ZERO;
        }
        if (value == Double.POSITIVE_INFINITY) {
            return Int128.MAX_VALUE;
        }
        if (value == Double.NEGATIVE_INFINITY) {
            return Int128.MIN_VALUE;
        }
        BigInteger integer = new BigDecimal(value).toBigInteger();
        if (integer.compareTo(MAXIMUM) > 0) {
            return Int128.MAX_VALUE;
        }
        if (integer.compareTo(MINIMUM) < 0) {
            return Int128.MIN_VALUE;
        }
        return from(integer);
    }
}
