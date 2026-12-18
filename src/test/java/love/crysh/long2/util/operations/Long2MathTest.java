package love.crysh.long2.util.operations;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;
import love.crysh.long2.binaries.binary256.Binary256;
import love.crysh.long2.binaries.binary640.Binary640;
import love.crysh.long2.binaries.binary256.baseline.Binary256Baseline;
import love.crysh.long2.integrals.Int1024;
import love.crysh.long2.integrals.Int256;
import love.crysh.long2.integrals.Int512;
import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.ImmutableBinary;
import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.util.interfaces.MutableBinary;

class Long2MathTest {
    @Test
    void forwardsBinary256ResultsBitForBit() {
        Binary256 multiplier = Binary256.of(3);
        Binary256 addend = Binary256.of(-15);
        byte[] nanBits = Binary256.NEGATIVE_INFINITY.toBytes();
        nanBits[nanBits.length - 1] = 1;
        for (Binary256 value : new Binary256[] {Binary256.of(5), Binary256.of(-6), Binary256.ONE.nextUp(),
                Binary256.MIN_VALUE, Binary256.MAX_VALUE, Binary256.ZERO, Binary256.NEGATIVE_ZERO,
                Binary256.POSITIVE_INFINITY, Binary256.NEGATIVE_INFINITY,
                Binary256.of(nanBits)}) {
            Binary<?> dynamic = value;
            Binary256 root = Long2Math.sqrt(value);
            Binary256 fused = Long2Math.fma(value, multiplier, addend);
            Binary256 remainder = Long2Math.ieeeRemainder(value, multiplier);
            Binary256 absolute = Long2Math.abs(value);
            assertRaw(Binary256.sqrt(value), root, Long2Math.sqrt(dynamic));
            assertRaw(Binary256.fma(value, multiplier, addend), fused, Long2Math.fma(dynamic, multiplier, addend));
            assertRaw(Binary256.ieeeRemainder(value, multiplier), remainder, Long2Math.ieeeRemainder(dynamic, multiplier));
            assertRaw(Binary256.abs(value), absolute, Long2Math.abs(dynamic));
            for (long scale : new long[] {Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE}) {
                Binary256 scaled = Long2Math.scalb(value, scale);
                assertRaw(Binary256.scalb(value, scale), scaled, Long2Math.scalb(dynamic, scale));
            }
        }
    }

    @Test
    void forwardsBinary640ResultsBitForBit() {
        Binary640 multiplier = Binary640.of(3);
        Binary640 addend = Binary640.of(-15);
        byte[] nanBits = Binary640.NEGATIVE_INFINITY.toBytes();
        nanBits[nanBits.length - 1] = 1;
        for (Binary640 value : new Binary640[] {Binary640.of(5), Binary640.of(-6), Binary640.ONE.nextUp(),
                Binary640.MIN_VALUE, Binary640.MAX_VALUE, Binary640.ZERO, Binary640.NEGATIVE_ZERO,
                Binary640.POSITIVE_INFINITY, Binary640.NEGATIVE_INFINITY,
                Binary640.of(nanBits)}) {
            Binary<?> dynamic = value;
            Binary640 root = Long2Math.sqrt(value);
            Binary640 fused = Long2Math.fma(value, multiplier, addend);
            Binary640 remainder = Long2Math.ieeeRemainder(value, multiplier);
            Binary640 absolute = Long2Math.abs(value);
            assertRaw(Binary640.sqrt(value), root, Long2Math.sqrt(dynamic));
            assertRaw(Binary640.fma(value, multiplier, addend), fused, Long2Math.fma(dynamic, multiplier, addend));
            assertRaw(Binary640.ieeeRemainder(value, multiplier), remainder, Long2Math.ieeeRemainder(dynamic, multiplier));
            assertRaw(Binary640.abs(value), absolute, Long2Math.abs(dynamic));
            for (long scale : new long[] {Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE}) {
                Binary640 scaled = Long2Math.scalb(value, scale);
                assertRaw(Binary640.scalb(value, scale), scaled, Long2Math.scalb(dynamic, scale));
            }
        }
    }

    @Test
    void forwardsBinary1280ResultsBitForBit() {
        Binary1280 multiplier = Binary1280.of(3);
        Binary1280 addend = Binary1280.of(-15);
        byte[] nanBits = Binary1280.NEGATIVE_INFINITY.toBytes();
        nanBits[nanBits.length - 1] = 1;
        for (Binary1280 value : new Binary1280[] {Binary1280.of(5), Binary1280.of(-6), Binary1280.ONE.nextUp(),
                Binary1280.MIN_VALUE, Binary1280.MAX_VALUE, Binary1280.ZERO, Binary1280.NEGATIVE_ZERO,
                Binary1280.POSITIVE_INFINITY, Binary1280.NEGATIVE_INFINITY, Binary1280.of(nanBits)}) {
            Binary<?> dynamic = value;
            Binary1280 root = Long2Math.sqrt(value);
            Binary1280 fused = Long2Math.fma(value, multiplier, addend);
            Binary1280 remainder = Long2Math.ieeeRemainder(value, multiplier);
            Binary1280 absolute = Long2Math.abs(value);
            assertRaw(Binary1280.sqrt(value), root, Long2Math.sqrt(dynamic));
            assertRaw(Binary1280.fma(value, multiplier, addend), fused, Long2Math.fma(dynamic, multiplier, addend));
            assertRaw(Binary1280.ieeeRemainder(value, multiplier), remainder, Long2Math.ieeeRemainder(dynamic, multiplier));
            assertRaw(Binary1280.abs(value), absolute, Long2Math.abs(dynamic));
            for (long scale : new long[] {Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE}) {
                Binary1280 scaled = Long2Math.scalb(value, scale);
                assertRaw(Binary1280.scalb(value, scale), scaled, Long2Math.scalb(dynamic, scale));
            }
        }
    }

    @Test
    void markerOverloadsPreserveImmutableAndMutableResultCategories() {
        ImmutableBinary<?> immutable = Binary1280.of(-9L);
        ImmutableBinary<?> immutablePositive = Binary1280.of(9L);
        ImmutableBinary<?> immutableMultiplier = Binary1280.of(2L);
        ImmutableBinary<?> immutableAddend = Binary1280.ONE;
        MutableBinary<?> mutable = MutableBinary1280.of(-9L);
        MutableBinary<?> mutablePositive = MutableBinary1280.of(9L);
        MutableBinary<?> mutableMultiplier = MutableBinary1280.of(2L);
        MutableBinary<?> mutableAddend = MutableBinary1280.of(1L);

        ImmutableBinary<?> immutableRoot = Long2Math.sqrt(immutablePositive);
        ImmutableBinary<?> immutableScaled = Long2Math.scalb(immutablePositive, 1);
        ImmutableBinary<?> immutableAbsolute = Long2Math.abs(immutable);
        ImmutableBinary<?> immutableFma =
                Long2Math.fma(immutablePositive, immutableMultiplier, immutableAddend);
        ImmutableBinary<?> immutableRemainder = Long2Math.ieeeRemainder(immutablePositive, immutableMultiplier);

        MutableBinary<?> mutableRoot = Long2Math.sqrt(mutablePositive);
        MutableBinary<?> mutableScaled = Long2Math.scalb(mutablePositive, 1);
        MutableBinary<?> mutableAbsolute = Long2Math.abs(mutable);
        MutableBinary<?> mutableFma = Long2Math.fma(mutablePositive, mutableMultiplier, mutableAddend);
        MutableBinary<?> mutableRemainder = Long2Math.ieeeRemainder(mutablePositive, mutableMultiplier);

        assertInstanceOf(Binary1280.class, immutableRoot);
        assertInstanceOf(Binary1280.class, immutableScaled);
        assertInstanceOf(Binary1280.class, immutableAbsolute);
        assertInstanceOf(Binary1280.class, immutableFma);
        assertInstanceOf(Binary1280.class, immutableRemainder);
        assertInstanceOf(MutableBinary1280.class, mutableRoot);
        assertInstanceOf(MutableBinary1280.class, mutableScaled);
        assertInstanceOf(MutableBinary1280.class, mutableAbsolute);
        assertInstanceOf(MutableBinary1280.class, mutableFma);
        assertInstanceOf(MutableBinary1280.class, mutableRemainder);

        assertNumericallyEquals(Binary1280.of(3L), immutableRoot);
        assertNumericallyEquals(Binary1280.of(18L), immutableScaled);
        assertNumericallyEquals(Binary1280.of(9L), immutableAbsolute);
        assertNumericallyEquals(Binary1280.of(19L), immutableFma);
        assertNumericallyEquals(Binary1280.ONE, immutableRemainder);
        assertNumericallyEquals(Binary1280.of(3L), mutableRoot);
        assertNumericallyEquals(Binary1280.of(18L), mutableScaled);
        assertNumericallyEquals(Binary1280.of(9L), mutableAbsolute);
        assertNumericallyEquals(Binary1280.of(19L), mutableFma);
        assertNumericallyEquals(Binary1280.ONE, mutableRemainder);
    }

    @Test
    void immutableMarkerOverloadsDispatchEverySupportedFormat() {
        ImmutableBinary<?>[] nines = {Binary256.of(9L), Binary640.of(9L), Binary1280.of(9L)};
        ImmutableBinary<?>[] negatives = {Binary256.of(-9L), Binary640.of(-9L), Binary1280.of(-9L)};
        ImmutableBinary<?>[] twos = {Binary256.of(2L), Binary640.of(2L), Binary1280.of(2L)};
        ImmutableBinary<?>[] ones = {Binary256.ONE, Binary640.ONE, Binary1280.ONE};
        Binary<?>[] expectedRoots = {Binary256.of(3L), Binary640.of(3L), Binary1280.of(3L)};
        Binary<?>[] expectedScaled = {Binary256.of(18L), Binary640.of(18L), Binary1280.of(18L)};
        Binary<?>[] expectedFma = {Binary256.of(19L), Binary640.of(19L), Binary1280.of(19L)};

        for (int i = 0; i < nines.length; i++) {
            ImmutableBinary<?> root = Long2Math.sqrt(nines[i]);
            ImmutableBinary<?> scaled = Long2Math.scalb(nines[i], 1);
            ImmutableBinary<?> absolute = Long2Math.abs(negatives[i]);
            ImmutableBinary<?> fma = Long2Math.fma(nines[i], twos[i], ones[i]);
            ImmutableBinary<?> remainder = Long2Math.ieeeRemainder(nines[i], twos[i]);

            assertSame(expectedRoots[i].getClass(), root.getClass());
            assertSame(expectedScaled[i].getClass(), scaled.getClass());
            assertSame(expectedScaled[i].getClass(), absolute.getClass());
            assertSame(expectedFma[i].getClass(), fma.getClass());
            assertSame(expectedRoots[i].getClass(), remainder.getClass());
            assertNumericallyEquals(expectedRoots[i], root);
            assertNumericallyEquals(expectedScaled[i], scaled);
            assertNumericallyEquals(expectedScaled[i].divide(twos[i]), absolute);
            assertNumericallyEquals(expectedFma[i], fma);
            assertNumericallyEquals(ones[i], remainder);
        }
    }

    @Test
    void forwardsInt256ResultsAndPreservesSelectedInstances() {
        Int256[] values = {Int256.ZERO, Int256.ONE, Int256.of(-1), Int256.of(5), Int256.of(5),
                Int256.of(-6), Int256.ONE.shift(63), Int256.ONE.shift(64),
                Int256.ONE.shift(64).negate(), Int256.MIN_VALUE, Int256.MAX_VALUE};
        for (Int256 value : values) {
            Integral<?> dynamic = value;
            byte[] before = value.toBytes();
            Int256 absolute = Long2Math.abs(value);
            assertRaw(Int256.abs(value), absolute, Long2Math.abs(dynamic));
            if (!value.isNegative()) {
                assertSame(value, absolute);
                assertSame(value, Long2Math.abs(dynamic));
            }
            for (Int256 other : values) {
                Integral<?> dynamicOther = other;
                Int256 larger = Long2Math.max(value, other);
                Int256 smaller = Long2Math.min(value, other);
                assertRaw(Int256.max(value, other), larger, Long2Math.max(dynamic, dynamicOther));
                assertRaw(Int256.min(value, other), smaller, Long2Math.min(dynamic, dynamicOther));
                assertSame(Int256.max(value, other), larger);
                assertSame(Int256.max(value, other), Long2Math.max(dynamic, dynamicOther));
                assertSame(Int256.min(value, other), smaller);
                assertSame(Int256.min(value, other), Long2Math.min(dynamic, dynamicOther));
            }
            assertArrayEquals(before, value.toBytes());
        }
    }

    @Test
    void forwardsInt512ResultsAndPreservesSelectedInstances() {
        Int512[] values = {Int512.ZERO, Int512.ONE, Int512.of(-1), Int512.of(5), Int512.of(5),
                Int512.of(-6), Int512.ONE.shift(63), Int512.ONE.shift(64),
                Int512.ONE.shift(64).negate(), Int512.MIN_VALUE, Int512.MAX_VALUE};
        for (Int512 value : values) {
            Integral<?> dynamic = value;
            byte[] before = value.toBytes();
            Int512 absolute = Long2Math.abs(value);
            assertRaw(Int512.abs(value), absolute, Long2Math.abs(dynamic));
            if (!value.isNegative()) {
                assertSame(value, absolute);
                assertSame(value, Long2Math.abs(dynamic));
            }
            for (Int512 other : values) {
                Integral<?> dynamicOther = other;
                Int512 larger = Long2Math.max(value, other);
                Int512 smaller = Long2Math.min(value, other);
                assertRaw(Int512.max(value, other), larger, Long2Math.max(dynamic, dynamicOther));
                assertRaw(Int512.min(value, other), smaller, Long2Math.min(dynamic, dynamicOther));
                assertSame(Int512.max(value, other), larger);
                assertSame(Int512.max(value, other), Long2Math.max(dynamic, dynamicOther));
                assertSame(Int512.min(value, other), smaller);
                assertSame(Int512.min(value, other), Long2Math.min(dynamic, dynamicOther));
            }
            assertArrayEquals(before, value.toBytes());
        }
    }

    @Test
    void forwardsInt1024ResultsAndPreservesSelectedInstances() {
        Int1024[] values = {Int1024.ZERO, Int1024.ONE, Int1024.of(-1), Int1024.of(5), Int1024.of(5),
                Int1024.of(-6), Int1024.ONE.shift(63), Int1024.ONE.shift(64),
                Int1024.ONE.shift(64).negate(), Int1024.MIN_VALUE, Int1024.MAX_VALUE};
        for (Int1024 value : values) {
            Integral<?> dynamic = value;
            byte[] before = value.toBytes();
            Int1024 absolute = Long2Math.abs(value);
            assertRaw(Int1024.abs(value), absolute, Long2Math.abs(dynamic));
            if (!value.isNegative()) {
                assertSame(value, absolute);
                assertSame(value, Long2Math.abs(dynamic));
            }
            for (Int1024 other : values) {
                Integral<?> dynamicOther = other;
                Int1024 larger = Long2Math.max(value, other);
                Int1024 smaller = Long2Math.min(value, other);
                assertRaw(Int1024.max(value, other), larger, Long2Math.max(dynamic, dynamicOther));
                assertRaw(Int1024.min(value, other), smaller, Long2Math.min(dynamic, dynamicOther));
                assertSame(Int1024.max(value, other), larger);
                assertSame(Int1024.max(value, other), Long2Math.max(dynamic, dynamicOther));
                assertSame(Int1024.min(value, other), smaller);
                assertSame(Int1024.min(value, other), Long2Math.min(dynamic, dynamicOther));
            }
            assertArrayEquals(before, value.toBytes());
        }
    }

    @Test
    void rejectsMixedFormatsInEveryOperandPosition() {
        Binary<?>[] values = {Binary256.ONE, Binary640.ONE, Binary1280.ONE};
        for (int i = 0; i < values.length; i++) {
            for (int j = i + 1; j < values.length; j++) {
                assertMixedFormatsRejected(values[i], values[j]);
                assertMixedFormatsRejected(values[j], values[i]);
            }
        }

        ImmutableBinary<?> narrow = Binary256.ONE;
        ImmutableBinary<?> wide = Binary640.ONE;
        assertThrows(IllegalArgumentException.class, () -> Long2Math.fma(narrow, wide, wide));
        assertThrows(IllegalArgumentException.class, () -> Long2Math.ieeeRemainder(narrow, wide));
    }

    private static void assertMixedFormatsRejected(Binary<?> left, Binary<?> right) {
        for (Executable call : new Executable[] {
                () -> Long2Math.fma(left, right, right),
                () -> Long2Math.fma(right, left, right),
                () -> Long2Math.fma(right, right, left),
                () -> Long2Math.ieeeRemainder(left, right)}) {
            var failure = assertThrows(IllegalArgumentException.class, call);
            assertTrue(failure.getMessage().contains(left.getClass().getName()));
            assertTrue(failure.getMessage().contains(right.getClass().getName()));
        }
    }

    @Test
    void rejectsUnknownImplementationsEvenWhenFormatsMatch() {
        Binary<?> unknown = Binary256Baseline.ONE;
        for (Executable call : new Executable[] {
                () -> Long2Math.sqrt(unknown),
                () -> Long2Math.fma(unknown, unknown, unknown),
                () -> Long2Math.scalb(unknown, 1),
                () -> Long2Math.ieeeRemainder(unknown, unknown),
                () -> Long2Math.abs(unknown)}) {
            var failure = assertThrows(IllegalArgumentException.class, call);
            assertTrue(failure.getMessage().contains("Unsupported Binary type"));
            assertTrue(failure.getMessage().contains(unknown.getClass().getName()));
        }
    }

    @Test
    void rejectsTypedNullsAndChecksAllOperandsBeforeDispatch() {
        Binary256 narrow = Binary256.ONE;
        Binary640 wide = Binary640.ONE;
        Binary1280 widest = Binary1280.ONE;
        Binary<?> missing = null;
        for (Executable call : new Executable[] {
                () -> Long2Math.sqrt((Binary256) null),
                () -> Long2Math.fma((Binary256) null, narrow, narrow),
                () -> Long2Math.scalb((Binary256) null, 1),
                () -> Long2Math.ieeeRemainder(narrow, null),
                () -> Long2Math.abs((Binary256) null),
                () -> Long2Math.sqrt((Binary640) null),
                () -> Long2Math.fma((Binary640) null, wide, wide),
                () -> Long2Math.scalb((Binary640) null, 1),
                () -> Long2Math.ieeeRemainder(wide, null),
                () -> Long2Math.abs((Binary640) null),
                () -> Long2Math.sqrt((Binary1280) null),
                () -> Long2Math.fma(null, widest, widest),
                () -> Long2Math.fma(widest, null, widest),
                () -> Long2Math.fma(widest, widest, null),
                () -> Long2Math.scalb((Binary1280) null, 1),
                () -> Long2Math.ieeeRemainder(null, widest),
                () -> Long2Math.ieeeRemainder(widest, null),
                () -> Long2Math.abs((Binary1280) null),
                () -> Long2Math.sqrt(missing),
                () -> Long2Math.fma(missing, narrow, wide),
                () -> Long2Math.fma(narrow, missing, wide),
                () -> Long2Math.fma(widest, wide, missing),
                () -> Long2Math.scalb(missing, 1),
                () -> Long2Math.ieeeRemainder(missing, narrow),
                () -> Long2Math.ieeeRemainder(widest, missing),
                () -> Long2Math.abs(missing)}) {
            assertThrows(NullPointerException.class, call);
        }

        ImmutableBinary<?> missingImmutable = null;
        MutableBinary<?> missingMutable = null;
        for (Executable call : new Executable[] {
                () -> Long2Math.sqrt(missingImmutable),
                () -> Long2Math.scalb(missingImmutable, 1),
                () -> Long2Math.abs(missingImmutable),
                () -> Long2Math.fma(missingImmutable, widest, widest),
                () -> Long2Math.fma(widest, missingImmutable, widest),
                () -> Long2Math.fma(widest, widest, missingImmutable),
                () -> Long2Math.ieeeRemainder(missingImmutable, widest),
                () -> Long2Math.ieeeRemainder(widest, missingImmutable),
                () -> Long2Math.sqrt(missingMutable),
                () -> Long2Math.scalb(missingMutable, 1),
                () -> Long2Math.abs(missingMutable),
                () -> Long2Math.fma(missingMutable, MutableBinary1280.of(1), MutableBinary1280.of(1)),
                () -> Long2Math.fma(MutableBinary1280.of(1), missingMutable, MutableBinary1280.of(1)),
                () -> Long2Math.fma(MutableBinary1280.of(1), MutableBinary1280.of(1), missingMutable),
                () -> Long2Math.ieeeRemainder(missingMutable, MutableBinary1280.of(1)),
                () -> Long2Math.ieeeRemainder(MutableBinary1280.of(1), missingMutable)}) {
            assertThrows(NullPointerException.class, call);
        }
    }

    @Test
    void rejectsMixedIntegerTypesInBothOperandPositions() {
        Integral<?>[] values = {Int256.ONE, Int512.ONE, Int1024.ONE, unknownInteger()};
        for (Integral<?> a : values) {
            for (Integral<?> b : values) {
                if (a.getClass() != b.getClass()) {
                    for (Executable call : new Executable[] {() -> Long2Math.max(a, b), () -> Long2Math.min(a, b)}) {
                        var failure = assertThrows(IllegalArgumentException.class, call);
                        assertTrue(failure.getMessage().contains(a.getClass().getName()));
                        assertTrue(failure.getMessage().contains(b.getClass().getName()));
                    }
                }
            }
        }
    }

    @Test
    void rejectsUnknownIntegerImplementations() {
        Integral<?> unknown = unknownInteger();
        for (Executable call : new Executable[] {
                () -> Long2Math.abs(unknown),
                () -> Long2Math.max(unknown, unknown),
                () -> Long2Math.min(unknown, unknown)}) {
            var failure = assertThrows(IllegalArgumentException.class, call);
            assertTrue(failure.getMessage().contains("Unsupported Integral type"));
            assertTrue(failure.getMessage().contains(unknown.getClass().getName()));
        }
    }

    @Test
    void rejectsTypedIntegerNullsAndChecksBothOperandsBeforeDispatch() {
        Int256 narrow = Int256.ONE;
        Int512 wide = Int512.ONE;
        Int1024 widest = Int1024.ONE;
        Integral<?> missing = null;
        for (Executable call : new Executable[] {
                () -> Long2Math.abs((Int256) null),
                () -> Long2Math.max((Int256) null, narrow),
                () -> Long2Math.max(narrow, null),
                () -> Long2Math.min((Int256) null, narrow),
                () -> Long2Math.min(narrow, null),
                () -> Long2Math.abs((Int512) null),
                () -> Long2Math.max((Int512) null, wide),
                () -> Long2Math.max(wide, null),
                () -> Long2Math.min((Int512) null, wide),
                () -> Long2Math.min(wide, null),
                () -> Long2Math.abs((Int1024) null),
                () -> Long2Math.max((Int1024) null, widest),
                () -> Long2Math.max(widest, null),
                () -> Long2Math.min((Int1024) null, widest),
                () -> Long2Math.min(widest, null),
                () -> Long2Math.abs(missing),
                () -> Long2Math.max(missing, missing),
                () -> Long2Math.min(missing, missing)}) {
            assertThrows(NullPointerException.class, call);
        }
        for (Integral<?> value : new Integral<?>[] {narrow, wide, widest, unknownInteger()}) {
            for (Executable call : new Executable[] {
                    () -> Long2Math.max(missing, value),
                    () -> Long2Math.max(value, missing),
                    () -> Long2Math.min(missing, value),
                    () -> Long2Math.min(value, missing)}) {
                assertThrows(NullPointerException.class, call);
            }
        }
    }

    private static Integral<?> unknownInteger() {
        return (Integral<?>) Proxy.newProxyInstance(Integral.class.getClassLoader(), new Class<?>[] {Integral.class},
                (proxy, method, arguments) -> {
                    throw new AssertionError("Unexpected integer operation " + method.getName());
                });
    }

    private static void assertRaw(Integral<?> expected, Integral<?> concrete, Integral<?> dynamic) {
        assertSame(expected.getClass(), dynamic.getClass());
        assertArrayEquals(expected.toBytes(), concrete.toBytes());
        assertArrayEquals(expected.toBytes(), dynamic.toBytes());
    }

    private static void assertNumericallyEquals(Binary<?> expected, Binary<?> actual) {
        assertEquals(Binary.Comparison.EQUAL, expected.compareNumerically(actual));
    }

    private static void assertRaw(Binary<?> expected, Binary<?> concrete, Binary<?> dynamic) {
        assertSame(expected.getClass(), dynamic.getClass());
        assertArrayEquals(expected.toBytes(), concrete.toBytes());
        assertArrayEquals(expected.toBytes(), dynamic.toBytes());
    }
}
