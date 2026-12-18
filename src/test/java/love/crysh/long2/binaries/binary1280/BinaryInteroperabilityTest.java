package love.crysh.long2.binaries.binary1280;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Random;
import java.util.function.BiFunction;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.MutableBinary;
import love.crysh.long2.binaries.binary256.Binary256;
import org.junit.jupiter.api.Test;

class BinaryInteroperabilityTest {
    @Test
    void mixedAddAndSubtractMatchRawSameTypeResults() {
        Binary1280 one = Binary1280.ONE, min = Binary1280.MIN_NORMAL;
        Binary1280 tiny = Binary1280.scalb(one.nextUp(), -Binary1280Encoding.PRECISION - 1L);
        Binary1280[] cases = {one, one.nextUp(), one.negate(), min, min.nextDown(),
                Binary1280.MIN_VALUE, tiny, Binary1280.ZERO, Binary1280.NEGATIVE_ZERO,
                Binary1280.MAX_VALUE, Binary1280.NEGATIVE_INFINITY, Binary1280.NaN};
        for (Binary1280 a : cases) {
            for (Binary1280 b : cases) {
                checkAddSubtract(a, b);
            }
        }
        Random random = new Random(1280);
        int[] distances = {0, 1, 17, 63, 64, 70, 1252, 1253, 1254};
        for (int i = 0; i < 240; i++) {
            int distance = distances[i % distances.length];
            Binary1280 a = dense(random, i % 11);
            Binary1280 b = dense(random, i % 11 + (i % 2 == 0 ? distance : -distance));
            checkAddSubtract(a, b);
        }
    }

    private static void checkAddSubtract(Binary1280 a, Binary1280 b) {
        MutableBinary1280 ma = MutableBinary1280.of(a.toBytes()), mb = MutableBinary1280.of(b.toBytes());
        Binary<?> immutable = a;
        MutableBinary<?> mutable = mb;
        assertArrayEquals(a.add(b).toBytes(), immutable.add(mb).toBytes());
        assertArrayEquals(a.subtract(b).toBytes(), immutable.subtract(mb).toBytes());
        assertArrayEquals(mb.add(ma).toBytes(), mutable.add(a).toBytes());
        assertArrayEquals(mb.subtract(ma).toBytes(), mutable.subtract(a).toBytes());
        byte[] sum = mb.add(ma).toBytes(), difference = mb.subtract(ma).toBytes();
        assertSame(mb, mutable.addAssign(a));
        assertArrayEquals(sum, mb.toBytes());
        mb.setRawBytes(b.toBytes());
        assertSame(mb, mutable.subtractAssign(a));
        assertArrayEquals(difference, mb.toBytes());
        assertArrayEquals(a.toBytes(), ma.toBytes());
    }

    private static Binary1280 dense(Random random, int exponent) {
        byte[] raw = Binary1280.scalb(Binary1280.ONE, exponent).toBytes();
        raw[0] |= (byte) (random.nextBoolean() ? 0x80 : 0);
        raw[3] |= (byte) random.nextInt(8);
        for (int i = 4; i < raw.length; i++) {
            raw[i] = (byte) random.nextInt(256);
        }
        return Binary1280.of(raw);
    }

    static void checkMixedMultiply(byte[] expected, Binary1280 a, Binary1280 b) {
        MutableBinary1280 ma = MutableBinary1280.of(a.toBytes()), mb = MutableBinary1280.of(b.toBytes());
        assertArrayEquals(expected, a.multiply(mb).toBytes());
        assertArrayEquals(expected, b.multiply(ma).toBytes());
        assertArrayEquals(expected, ma.multiply(b).toBytes());
        assertArrayEquals(expected, mb.multiply(a).toBytes());
        assertSame(ma, ma.multiplyAssign(b));
        assertSame(mb, mb.multiplyAssign(a));
        assertArrayEquals(expected, ma.toBytes());
        assertArrayEquals(expected, mb.toBytes());
    }

    @Test
    void mixedMultiplyKeepsCompactAndSingleWordPaths() throws ReflectiveOperationException {
        Binary1280 a = Binary1280.of(7), b = Binary1280.of(-11);
        MutableBinary1280 target = MutableBinary1280.of(a.toBytes());
        var workspace = MutableBinary1280.class.getDeclaredField("workspace");
        workspace.setAccessible(true);
        assertSame(target, target.multiplyAssign(b));
        assertNull(workspace.get(target));
        checkMixedMultiply(Binary1280.of(-77).toBytes(), a, b);
        for (Binary1280 wide : new Binary1280[] {dense(new Random(9), -45), Binary1280.MIN_VALUE,
                Binary1280.MAX_VALUE, Binary1280.NaN, Binary1280.NEGATIVE_INFINITY, Binary1280.NEGATIVE_ZERO}) {
            checkMixedMultiply(a.multiply(wide).toBytes(), a, wide);
        }
    }

    @Test
    void mixedDivisionAndRemaindersMatchReferencesIncludingEveryStaticPair() {
        Random random = new Random(17);
        Binary1280[] values = {Binary1280.of(5), Binary1280.of(3), Binary1280.of(2), Binary1280.of(-7),
                Binary1280.NEGATIVE_ZERO, Binary1280.NaN, Binary1280.POSITIVE_INFINITY, Binary1280.MIN_VALUE,
                Binary1280.MIN_NORMAL.nextDown(), dense(random, 4000), dense(random, 0), dense(random, -4000)};
        for (Binary1280 a : values) {
            for (Binary1280 b : values) {
                MutableBinary1280 ma = MutableBinary1280.of(a.toBytes()), mb = MutableBinary1280.of(b.toBytes());
                byte[] quotient = a.divide(b).toBytes(), modulo = a.remainder(b).toBytes();
                byte[] ieee = Binary1280.ieeeRemainder(a, b).toBytes();
                if (a.isFinite() && b.isFinite() && !a.isZero() && !b.isZero()) {
                    assertArrayEquals(Binary1280Reference.divide(a, b).toBytes(), quotient);
                    assertArrayEquals(Binary1280Reference.remainder(a, b).toBytes(), modulo);
                    assertArrayEquals(Binary1280Reference.nearestEvenRemainder(a, b).toBytes(), ieee);
                }
                assertArrayEquals(quotient, a.divide(mb).toBytes());
                assertArrayEquals(quotient, ma.divide(b).toBytes());
                assertArrayEquals(modulo, a.remainder(mb).toBytes());
                assertArrayEquals(modulo, ma.remainder(b).toBytes());
                for (Binary<?> left : new Binary<?>[] {a, ma}) {
                    for (Binary<?> right : new Binary<?>[] {b, mb}) {
                        assertArrayEquals(ieee, Binary1280.ieeeRemainder(left, right).toBytes());
                        assertArrayEquals(ieee, MutableBinary1280.ieeeRemainder(left, right).toBytes());
                    }
                }
                assertSame(ma, ma.divideAssign(b));
                assertArrayEquals(quotient, ma.toBytes());
                assertSame(ma, ma.setRawBytes(a.toBytes()).remainderAssign(b));
                assertArrayEquals(modulo, ma.toBytes());
                assertSame(ma, ma.setRawBytes(a.toBytes()).ieeeRemainderAssign(b));
                assertArrayEquals(ieee, ma.toBytes());
                assertArrayEquals(b.toBytes(), mb.toBytes());
            }
        }
    }

    @Test
    void mixedCancellationDoesNotInitializeWorkspace() throws ReflectiveOperationException {
        var workspace = MutableBinary1280.class.getDeclaredField("workspace");
        workspace.setAccessible(true);
        MutableBinary1280 target = MutableBinary1280.of("1.23456789");
        Binary1280 start = target.toImmutable();
        assertSame(target, target.subtractAssign(start.nextDown()));
        assertArrayEquals(start.subtract(start.nextDown()).toBytes(), target.toBytes());
        assertNull(workspace.get(target));
        target.set(start);
        assertSame(target, target.subtractAssign(start));
        assertArrayEquals(Binary1280.ZERO.toBytes(), target.toBytes());
        assertNull(workspace.get(target));
    }

    @Test
    void thirdPartyAssignCallbacksCannotMutateReceiverDuringValidationOrReading() throws ReflectiveOperationException {
        MutableBinary1280 target = MutableBinary1280.of(17);
        var wordsField = MutableBinary1280.class.getDeclaredField("workspace");
        var digitsField = MutableBinary1280.class.getDeclaredField("divisionWorkspace");
        wordsField.setAccessible(true);
        digitsField.setAccessible(true);
        long[] work = target.workspace(80);
        int[] digits = target.divisionWorkspace(120);
        work[0] = 123;
        digits[0] = 456;
        long[] saved = work.clone();
        int[] savedDigits = digits.clone();
        byte[] before = target.toBytes();
        List<BiFunction<MutableBinary1280, Binary<?>, MutableBinary1280>> assigns = List.of(
                MutableBinary1280::addAssign, MutableBinary1280::subtractAssign, MutableBinary1280::multiplyAssign,
                MutableBinary1280::divideAssign, MutableBinary1280::remainderAssign,
                MutableBinary1280::ieeeRemainderAssign, (left, right) -> left.fmaAssign(Binary1280.ONE, right));
        for (String method : new String[] {"format", "getSignificandLong"}) {
            Binary<?> external = external(Binary1280.ONE, method, () -> target.set(99));
            for (var assign : assigns) {
                assertThrows(IllegalStateException.class, () -> assign.apply(target, external));
                assertArrayEquals(before, target.toBytes());
                assertSame(work, wordsField.get(target));
                assertSame(digits, digitsField.get(target));
                assertArrayEquals(saved, work);
                assertArrayEquals(savedDigits, digits);
            }
        }
        assertSame(target, target.addAssign(external(Binary1280.ONE, "isNaN", () -> {})));
        assertArrayEquals(Binary1280.of(18).toBytes(), target.toBytes());
    }

    private static Binary<?> external(Binary1280 value, String callback, Runnable action) {
        return (Binary<?>) Proxy.newProxyInstance(Binary.class.getClassLoader(), new Class<?>[] {Binary.class},
                (proxy, method, args) -> {
                    if (method.getName().equals(callback)) {
                        action.run();
                    }
                    return method.invoke(value, args);
                });
    }

    static void checkMixedFma(byte[] expected, Binary1280 a, Binary1280 b, Binary1280 c) {
        MutableBinary1280 ma = MutableBinary1280.of(a.toBytes()), mb = MutableBinary1280.of(b.toBytes());
        MutableBinary1280 mc = MutableBinary1280.of(c.toBytes());
        for (Binary<?> x : new Binary<?>[] {a, ma}) {
            for (Binary<?> y : new Binary<?>[] {b, mb}) {
                for (Binary<?> z : new Binary<?>[] {c, mc}) {
                    assertArrayEquals(expected, Binary1280.fma(x, y, z).toBytes());
                    MutableBinary1280 result = MutableBinary1280.fma(x, y, z);
                    assertArrayEquals(expected, result.toBytes());
                    assertNotSame(ma, result);
                    assertNotSame(mb, result);
                    assertNotSame(mc, result);
                }
            }
        }
        for (Binary<?> y : new Binary<?>[] {b, mb}) {
            for (Binary<?> z : new Binary<?>[] {c, mc}) {
                MutableBinary1280 target = MutableBinary1280.of(a.toBytes());
                MutableBinary<?> view = target;
                assertSame(target, view.fmaAssign(y, z));
                assertArrayEquals(expected, target.toBytes());
            }
        }
        assertArrayEquals(a.toBytes(), ma.toBytes());
        assertArrayEquals(b.toBytes(), mb.toBytes());
        assertArrayEquals(c.toBytes(), mc.toBytes());
    }

    @Test
    void mixedFmaPreservesSpecialValuesAndReceiverAliases() {
        for (Binary1280 a : new Binary1280[] {Binary1280.NEGATIVE_ZERO, Binary1280.ZERO, Binary1280.of(7),
                Binary1280.MIN_VALUE, Binary1280.POSITIVE_INFINITY, Binary1280.NaN}) {
            for (Binary1280 b : new Binary1280[] {Binary1280.NEGATIVE_ZERO, Binary1280.of(-3),
                    Binary1280.of(0.5), Binary1280.NEGATIVE_INFINITY}) {
                for (Binary1280 c : new Binary1280[] {Binary1280.NEGATIVE_ZERO, Binary1280.of(2),
                        Binary1280.MIN_VALUE, Binary1280.POSITIVE_INFINITY, Binary1280.NaN}) {
                    checkMixedFma(Binary1280.fma(a, b, c).toBytes(), a, b, c);
                }
                MutableBinary1280 target = MutableBinary1280.of(a.toBytes());
                assertSame(target, target.fmaAssign(target, b));
                assertArrayEquals(Binary1280.fma(a, a, b).toBytes(), target.toBytes());
                target.setRawBytes(a.toBytes());
                assertSame(target, target.fmaAssign(b, target));
                assertArrayEquals(Binary1280.fma(a, b, a).toBytes(), target.toBytes());
            }
        }
    }

    @Test
    void fmaKeepsThirdPartyValidationOrderAndOperandReadTiming() {
        Binary1280 one = Binary1280.ONE, two = Binary1280.of(2);
        MutableBinary1280 source = MutableBinary1280.of(3);
        Binary<?> mutatesEarlierOperand = external(two, "format", () -> source.set(99));
        assertArrayEquals(Binary1280.of(7).toBytes(), Binary1280.fma(source, mutatesEarlierOperand, one).toBytes());
        assertArrayEquals(Binary1280.of(99).toBytes(), source.toBytes());

        var failure = new IllegalStateException("reading first operand");
        Binary<?> throwsReading = external(one, "isNaN", () -> { throw failure; });
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> Binary1280.fma(throwsReading, one, Binary256.ONE)));
        assertThrows(IllegalArgumentException.class, () -> MutableBinary1280.fma(throwsReading, one, Binary256.ONE));
        assertThrows(NullPointerException.class, () -> Binary1280.fma(throwsReading, one, null));
        assertThrows(NullPointerException.class, () -> MutableBinary1280.fma(throwsReading, one, null));
        for (String callback : new String[] {"format", "getSignificandLong"}) {
            Binary<?> reentrant = external(one, callback, () -> source.fmaAssign(one, one));
            assertThrows(IllegalStateException.class, () -> source.fmaAssign(two, reentrant));
            assertArrayEquals(Binary1280.of(99).toBytes(), source.toBytes());
        }
        assertSame(source, source.fmaAssign(two, external(one, "isNaN", () -> {})));
        assertArrayEquals(Binary1280.of(199).toBytes(), source.toBytes());
    }

    @Test
    void unaryMixedPathsAndFactoryPreserveSpecialValuesAndScalingBoundaries() {
        byte[] payload = Binary1280.POSITIVE_INFINITY.toBytes();
        payload[0] |= (byte) 0x80;
        payload[159] = 1;
        for (Binary1280 value : new Binary1280[] {Binary1280.of(payload), Binary1280.NEGATIVE_ZERO,
                Binary1280.ZERO, Binary1280.NEGATIVE_INFINITY, Binary1280.POSITIVE_INFINITY,
                Binary1280.MIN_VALUE, Binary1280.MIN_NORMAL, Binary1280.MIN_NORMAL.nextDown(),
                Binary1280.MAX_VALUE, Binary1280.of("-1.23456789"), Binary1280.of("1.23456789")}) {
            byte[] bits = value.toBytes();
            MutableBinary1280 mutable = MutableBinary1280.of(bits);
            assertArrayEquals(Binary1280.of(value).toBytes(), Binary1280.of(mutable).toBytes());
            assertArrayEquals(bits, mutable.toImmutable().toBytes());
            assertArrayEquals(Binary1280.abs(value).toBytes(), Binary1280.abs(mutable).toBytes());
            assertArrayEquals(MutableBinary1280.abs(mutable).toBytes(), MutableBinary1280.abs(value).toBytes());
            assertArrayEquals(Binary1280.sqrt(value).toBytes(), Binary1280.sqrt(mutable).toBytes());
            assertArrayEquals(MutableBinary1280.sqrt(mutable).toBytes(), MutableBinary1280.sqrt(value).toBytes());
            for (long factor : new long[] {Long.MIN_VALUE, Long.MAX_VALUE, -1253, -1252, -1251, -1, 0, 1,
                    Binary1280Encoding.QMIN - 1L, Binary1280Encoding.QMIN, Binary1280Encoding.EMIN,
                    Binary1280Encoding.EMAX, Binary1280Encoding.EMAX + 1L}) {
                assertArrayEquals(Binary1280.scalb(value, factor).toBytes(), Binary1280.scalb(mutable, factor).toBytes());
                assertArrayEquals(MutableBinary1280.scalb(mutable, factor).toBytes(),
                        MutableBinary1280.scalb(value, factor).toBytes());
            }
            assertArrayEquals(bits, mutable.toBytes());
        }
    }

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
