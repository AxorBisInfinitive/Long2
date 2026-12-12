package love.crysh.long2;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import love.crysh.long2.ints.Int128;
import love.crysh.long2.ints.Int256;

class Int128MathCoreTest {
    @Test
    void dispatchesConcreteAndInterfaceIntegerOperations() {
        Int128 negative = Int128.of(-5);
        Int128 positive = Int128.of(7);
        Int<?> dynamicNegative = negative;
        Int<?> dynamicPositive = positive;

        assertEquals(Int128.of(5), MathCore.abs(negative));
        assertEquals(Int128.of(5), MathCore.abs(dynamicNegative));
        assertSame(positive, MathCore.abs(positive));
        assertSame(positive, MathCore.max(negative, positive));
        assertSame(positive, MathCore.max(dynamicNegative, dynamicPositive));
        assertSame(negative, MathCore.min(negative, positive));
        assertSame(negative, MathCore.min(dynamicNegative, dynamicPositive));
    }

    @Test
    void retainsMixedConcreteTypeRejection() {
        assertThrows(IllegalArgumentException.class, () -> MathCore.max(Int128.ONE, Int256.ONE));
        assertThrows(IllegalArgumentException.class, () -> MathCore.min(Int128.ONE, Int256.ONE));
    }
}
