package love.crysh.long2.util.operations;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import love.crysh.long2.integrals.Int128;
import love.crysh.long2.integrals.Int256;
import love.crysh.long2.util.interfaces.Integral;

class Int128Long2MathTest {
    @Test
    void dispatchesConcreteAndInterfaceIntegerOperations() {
        Int128 negative = Int128.of(-5);
        Int128 positive = Int128.of(7);
        Integral<?> dynamicNegative = negative;
        Integral<?> dynamicPositive = positive;

        assertEquals(Int128.of(5), Long2Math.abs(negative));
        assertEquals(Int128.of(5), Long2Math.abs(dynamicNegative));
        assertSame(positive, Long2Math.abs(positive));
        assertSame(positive, Long2Math.max(negative, positive));
        assertSame(positive, Long2Math.max(dynamicNegative, dynamicPositive));
        assertSame(negative, Long2Math.min(negative, positive));
        assertSame(negative, Long2Math.min(dynamicNegative, dynamicPositive));
    }

    @Test
    void retainsMixedConcreteTypeRejection() {
        assertThrows(IllegalArgumentException.class, () -> Long2Math.max(Int128.ONE, Int256.ONE));
        assertThrows(IllegalArgumentException.class, () -> Long2Math.min(Int128.ONE, Int256.ONE));
    }
}
