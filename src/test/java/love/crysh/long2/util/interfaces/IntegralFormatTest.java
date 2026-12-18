package love.crysh.long2.util.interfaces;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import love.crysh.long2.integrals.Int256;

class IntegralFormatTest {
    @ParameterizedTest
    @ValueSource(ints = {64, 128, 192, 256, 320, 1024, 2147483584})
    void acceptsPositiveWordAlignedWidths(int width) {
        assertEquals(width, new Integral.Format(width).bitWidth());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -256, -64, -1, 0, 1, 63, 65, 255, Integer.MAX_VALUE})
    void rejectsNonpositiveOrUnalignedWidths(int width) {
        assertThrowsExactly(IllegalArgumentException.class, () -> new Integral.Format(width));
    }

    @Test
    void comparesFormatsByWidth() {
        Integral.Format format = new Integral.Format(256), same = new Integral.Format(256);
        assertEquals(format, same);
        assertEquals(format.hashCode(), same.hashCode());
        assertNotEquals(format, new Integral.Format(512));
    }

    @Test
    void reportsTheSameWidthForEveryValueWithoutChangingBitLengthSemantics() {
        assertEquals(new Integral.Format(256), Int256.FORMAT);
        for (Integral<?> value : List.of(Int256.ZERO, Int256.ONE, Int256.of(-1L), Int256.MIN_VALUE, Int256.MAX_VALUE)) {
            assertEquals(Int256.FORMAT, value.format());
            assertEquals(value.format().bitWidth() / 8, value.toBytes().length);
        }
        assertEquals(0, Int256.ZERO.bitLength());
        assertEquals(0, Int256.of(-1L).bitLength());
        assertEquals(255, Int256.MIN_VALUE.bitLength());
    }
}
