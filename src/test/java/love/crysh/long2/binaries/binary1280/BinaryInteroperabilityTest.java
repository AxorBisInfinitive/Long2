package love.crysh.long2.binaries.binary1280;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.function.BiFunction;

import love.crysh.long2.Binary;
import love.crysh.long2.MutableBinary;
import love.crysh.long2.binaries.binary256.Binary256;
import org.junit.jupiter.api.Test;

class BinaryInteroperabilityTest {
    @Test
    void mixedPureOperationsKeepReceiverTypeAndDoNotMutateInputs() {
        Binary1280 immutableFive = Binary1280.of(5L);
        MutableBinary1280 mutableThree = MutableBinary1280.of(3L);
        assertEquals(Binary1280.of(8L), immutableFive.add(mutableThree));
        assertEquals(Binary1280.of(8L), mutableThree.add(immutableFive).toImmutable());

        Binary<?> mutableOperand = mutableThree;
        Binary<?> immutableOperand = immutableFive;

        Binary1280 immutableSum = immutableFive.add(mutableOperand);
        Binary1280 immutableDifference = immutableFive.subtract(mutableOperand);
        Binary1280 immutableProduct = immutableFive.multiply(mutableOperand);
        Binary1280 immutableQuotient = immutableFive.divide(mutableOperand);
        Binary1280 immutableRemainder = immutableFive.remainder(mutableOperand);

        MutableBinary1280 mutableSum = mutableThree.add(immutableOperand);
        MutableBinary1280 mutableDifference = mutableThree.subtract(immutableOperand);
        MutableBinary1280 mutableProduct = mutableThree.multiply(immutableOperand);
        MutableBinary1280 mutableQuotient = mutableThree.divide(immutableOperand);
        MutableBinary1280 mutableRemainder = mutableThree.remainder(immutableOperand);

        assertEquals(Binary1280.of(8L), immutableSum);
        assertEquals(Binary1280.of(2L), immutableDifference);
        assertEquals(Binary1280.of(15L), immutableProduct);
        assertEquals(Binary1280.of(5L).divide(Binary1280.of(3L)), immutableQuotient);
        assertEquals(Binary1280.of(2L), immutableRemainder);

        assertEquals(Binary1280.of(8L), mutableSum.toImmutable());
        assertEquals(Binary1280.of(-2L), mutableDifference.toImmutable());
        assertEquals(Binary1280.of(15L), mutableProduct.toImmutable());
        assertEquals(Binary1280.of(3L).divide(Binary1280.of(5L)), mutableQuotient.toImmutable());
        assertEquals(Binary1280.of(3L), mutableRemainder.toImmutable());

        assertNotSame(mutableThree, mutableSum);
        assertNotSame(mutableThree, mutableProduct);
        assertEquals(Binary1280.of(5L), immutableFive);
        assertEquals(Binary1280.of(3L), mutableThree.toImmutable());
    }

    @Test
    void mixedAssignOperationsRetainReceiverAndReadImmutableOperands() {
        Binary1280 three = Binary1280.of(3L);
        MutableBinary1280 target = MutableBinary1280.of(5L);
        Binary<?> operand = three;

        assertSame(target, target.addAssign(operand));
        assertEquals(Binary1280.of(8L), target.toImmutable());
        assertSame(target, target.subtractAssign(operand));
        assertEquals(Binary1280.of(5L), target.toImmutable());
        assertSame(target, target.multiplyAssign(operand));
        assertEquals(Binary1280.of(15L), target.toImmutable());
        assertSame(target, target.divideAssign(operand));
        assertEquals(Binary1280.of(5L), target.toImmutable());
        assertSame(target, target.remainderAssign(operand));
        assertEquals(Binary1280.of(2L), target.toImmutable());

        MutableBinary1280 fused = MutableBinary1280.of(2L);
        assertSame(fused, fused.fmaAssign(three, Binary1280.of(4L)));
        assertEquals(Binary1280.of(10L), fused.toImmutable());
        assertEquals(Binary1280.of(3L), three);
    }

    @Test
    void mixedStaticMathFunctionsReturnTheInvokingImplementation() {
        MutableBinary1280 mutableThree = MutableBinary1280.of(3L);
        Binary<?> three = mutableThree;
        Binary<?> four = Binary1280.of(4L);

        Binary1280 immutableFma = Binary1280.fma(Binary1280.of(2L), three, four);
        MutableBinary1280 mutableFma = MutableBinary1280.fma(Binary1280.of(2L), three, four);
        assertEquals(Binary1280.of(10L), immutableFma);
        assertEquals(Binary1280.of(10L), mutableFma.toImmutable());
        assertNotSame(mutableThree, mutableFma);

        assertEquals(Binary1280.of(-1L),
                Binary1280.ieeeRemainder(Binary1280.of(5L), mutableThree));
        assertEquals(Binary1280.of(-1L),
                MutableBinary1280.ieeeRemainder(Binary1280.of(5L), mutableThree).toImmutable());
        assertEquals(Binary1280.of(2L), Binary1280.sqrt((Binary<?>) MutableBinary1280.of(4L)));
        assertEquals(Binary1280.of(2L), MutableBinary1280.sqrt(Binary1280.of(4L)).toImmutable());
        assertEquals(Binary1280.of(6L), Binary1280.scalb((Binary<?>) mutableThree, 1));
        assertEquals(Binary1280.of(4L), MutableBinary1280.scalb(Binary1280.of(2L), 1).toImmutable());
        assertEquals(Binary1280.of(3L), Binary1280.abs((Binary<?>) MutableBinary1280.of(-3L)));
        assertEquals(Binary1280.of(3L), MutableBinary1280.abs(Binary1280.of(-3L)).toImmutable());
    }

    @Test
    void numericComparisonIsExactAcrossFormats() {
        Binary<?> one256 = Binary256.ONE;
        Binary<?> next1280 = Binary1280.ONE.nextUp();
        assertEquals(Binary.Comparison.LESS, one256.compareNumerically(next1280));
        assertEquals(Binary.Comparison.GREATER, next1280.compareNumerically(one256));
        assertEquals(Binary.Comparison.EQUAL,
                Binary256.NEGATIVE_ZERO.compareNumerically(Binary1280.ZERO));
        assertEquals(Binary.Comparison.GREATER,
                Binary256.NEGATIVE_ZERO.compareNumerically(Binary1280.MIN_VALUE.negate()));
        assertEquals(Binary.Comparison.UNORDERED,
                Binary256.NaN.compareNumerically(Binary1280.ONE));
        assertEquals(Binary.Comparison.LESS,
                Binary1280.MIN_VALUE.compareNumerically(Binary256.MIN_VALUE));
    }

    @Test
    void mismatchedArithmeticFormatsFailBeforeMutatingAndNullRemainsRejected() {
        Binary1280 immutable = Binary1280.of(7L);
        MutableBinary1280 mutable = MutableBinary1280.of(7L);
        byte[] before = mutable.toBytes();

        assertThrows(IllegalArgumentException.class, () -> immutable.multiply(Binary256.ONE));
        assertThrows(IllegalArgumentException.class, () -> mutable.addAssign(Binary256.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> Binary1280.fma(Binary1280.ONE, Binary256.ONE, Binary1280.ONE));
        assertArrayEquals(before, mutable.toBytes());
        assertThrows(NullPointerException.class, () -> immutable.add(null));
        assertThrows(NullPointerException.class,
                () -> mutable.fmaAssign(Binary1280.ONE, null));

        Binary<?> immutableView = immutable;
        MutableBinary<?> mutableView = mutable;
        assertThrows(NullPointerException.class, () -> immutableView.add(null));
        assertThrows(NullPointerException.class, () -> mutableView.addAssign(null));
    }

    @Test
    void interfaceMethodsKeepDistinctErasedSignatures() throws ReflectiveOperationException {
        Method sameType = Binary.class.getMethod("multiply", Binary.class);
        Method crossType = Binary.class.getMethod("multiply", Object.class);
        Method sameMutableType = MutableBinary.class.getMethod("multiplyAssign", MutableBinary.class);
        Method crossMutableType = MutableBinary.class.getMethod("multiplyAssign", Binary.class);

        assertNotEquals(sameType, crossType);
        assertNotEquals(sameMutableType, crossMutableType);

        BiFunction<Binary1280, Binary1280, Binary1280> exactReference = Binary1280::add;
        BiFunction<Binary1280, MutableBinary1280, Binary1280> mixedReference = Binary1280::add;
        BiFunction<MutableBinary1280, Binary1280, MutableBinary1280> mutableReference =
                MutableBinary1280::add;
        assertEquals(Binary1280.of(5L), exactReference.apply(Binary1280.of(2L), Binary1280.of(3L)));
        assertEquals(Binary1280.of(5L),
                mixedReference.apply(Binary1280.of(2L), MutableBinary1280.of(3L)));
        assertEquals(Binary1280.of(5L),
                mutableReference.apply(MutableBinary1280.of(2L), Binary1280.of(3L)).toImmutable());
    }
}
