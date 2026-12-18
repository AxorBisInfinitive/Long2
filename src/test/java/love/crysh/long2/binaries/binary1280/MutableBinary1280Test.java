package love.crysh.long2.binaries.binary1280;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Random;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.Integral;
import love.crysh.long2.util.operations.Long2Math;
import love.crysh.long2.binaries.binary1280.Binary1280Reference.Dyadic;
import org.junit.jupiter.api.Test;

import static love.crysh.long2.binaries.binary1280.Binary1280Encoding.*;
import static love.crysh.long2.binaries.binary1280.Binary1280Reference.*;

class MutableBinary1280Test {
    @Test
    void subnormalDivisionReachesBaselineDigitAndTenWordPaths() throws ReflectiveOperationException {
        BigInteger one = BigInteger.ONE, hidden = one.shiftLeft(FRACTION_BITS);
        Binary1280 numerator = round(false, hidden.add(BigInteger.valueOf(3)), one, QMIN);
        Binary1280 divisor = round(false, hidden.add(one), one, 0);
        MutableBinary1280 target = MutableBinary1280.of(numerator);
        MutableBinary1280 other = MutableBinary1280.of(divisor);
        var scratch = MutableBinary1280.class.getDeclaredField("divisionWorkspace");
        scratch.setAccessible(true);
        var words = MutableBinary1280.class.getDeclaredField("workspace");
        words.setAccessible(true);
        byte[] expected = Binary1280Reference.divide(numerator, divisor).toBytes();
        MutableBinary1280 quotient = target.divide(other);
        assertArrayEquals(expected, quotient.toBytes());
        assertNull(scratch.get(quotient));
        assertNull(scratch.get(target));
        assertSame(target, target.divideAssign(other));
        assertArrayEquals(expected, target.toBytes());
        int[] digits = (int[]) scratch.get(target);
        assertNotNull(digits);
        Arrays.fill(digits, -1);
        assertArrayEquals(expected, target.set(numerator).divideAssign(other).toBytes());
        assertSame(digits, scratch.get(target));

        divisor = round(false, one.setBit(615), one, 0);
        other.set(divisor);
        MutableBinary1280 cold = MutableBinary1280.of(0);
        for (int shift : new int[] {1230, 1231}) {
            numerator = fromRaw(one.shiftLeft(shift));
            assertTrue(numerator.isSubnormal());
            expected = Binary1280Reference.divide(numerator, divisor).toBytes();
            assertArrayEquals(expected, cold.set(numerator).divideAssign(other).toBytes());
            assertNull(scratch.get(cold));
            assertEquals(90, ((long[]) words.get(cold)).length, "20 dividend words + 10 normalized divisor words");
            MutableBinary1280 mixed = MutableBinary1280.of(numerator.toBytes());
            assertSame(mixed, mixed.divideAssign(divisor));
            assertArrayEquals(expected, mixed.toBytes());
            assertNull(scratch.get(mixed));
            assertEquals(90, ((long[]) words.get(mixed)).length);
        }
    }

    @Test
    void divisionWorkspaceGrowsOnlyForTheSelectedPath() throws ReflectiveOperationException {
        var scratch = MutableBinary1280.class.getDeclaredField("workspace");
        scratch.setAccessible(true);
        MutableBinary1280 target = MutableBinary1280.of(6), two = MutableBinary1280.of(2);
        MutableBinary1280 pure = target.divide(two);
        assertEquals(MutableBinary1280.of(3), pure);
        assertNull(scratch.get(target));
        assertNull(scratch.get(pure));
        assertSame(target, target.divideAssign(two));
        assertEquals(pure, target);
        assertEquals(WORDS, ((long[]) scratch.get(target)).length);
        MutableBinary1280 mixed = MutableBinary1280.of(6);
        assertSame(mixed, mixed.divideAssign(Binary1280.of(2)));
        assertEquals(pure, mixed);
        assertEquals(WORDS, ((long[]) scratch.get(mixed)).length);

        MutableBinary1280 three = MutableBinary1280.of(3);
        MutableBinary1280 large = MutableBinary1280.of(Binary1280.MAX_VALUE);
        assertEquals(Binary1280.POSITIVE_INFINITY, large.divideAssign(MutableBinary1280.of(0.75)).toImmutable());
        assertEquals(2 * WORDS, ((long[]) scratch.get(large)).length);
        MutableBinary1280 tiny = MutableBinary1280.of(Binary1280.MIN_VALUE);
        assertEquals(Binary1280.ZERO, tiny.divideAssign(three).toImmutable());
        assertEquals(2 * WORDS, ((long[]) scratch.get(tiny)).length);
        assertArrayEquals(Binary1280Reference.divide(Binary1280.ONE, Binary1280.of(3)).toBytes(),
                target.set(1).divideAssign(three).toBytes());
        assertEquals(3 * WORDS + 1, ((long[]) scratch.get(target)).length);

        Binary1280 a = normal(false, 0, BigInteger.ONE), b = normal(false, 0, BigInteger.valueOf(3));
        assertArrayEquals(Binary1280Reference.divide(a, b).toBytes(),
                target.set(a).divideAssign(MutableBinary1280.of(b)).toBytes());
        long[] wide = (long[]) scratch.get(target);
        assertEquals(120, wide.length);
        Arrays.fill(wide, -1);
        assertEquals(pure, target.set(6).divideAssign(two));
        assertSame(wide, scratch.get(target));
    }

    @Test
    void fmaWorkspacePreservesTheProductAndOnlyGrowsForAlignmentWhenNeeded() throws ReflectiveOperationException {
        var scratch = MutableBinary1280.class.getDeclaredField("workspace");
        scratch.setAccessible(true);
        Binary1280 three = Binary1280.of(3), four = Binary1280.of(4), tiny = power(-2600), large = power(2000);
        Binary1280[] addends = {Binary1280.ZERO, large, tiny, three};
        int[] capacities = {60, 42, 60, 62};
        for (int i = 0; i < addends.length; i++) {
            MutableBinary1280 target = MutableBinary1280.of(three), multiplier = MutableBinary1280.of(four);
            MutableBinary1280 addend = i == 3 ? target : MutableBinary1280.of(addends[i]);
            byte[] expected = fmaReference(three, four, addends[i]).toBytes();
            MutableBinary1280 pure = MutableBinary1280.fma(target, multiplier, addend);
            assertArrayEquals(expected, pure.toBytes());
            assertNull(scratch.get(pure));
            assertNull(scratch.get(target));
            assertSame(target, target.fmaAssign(multiplier, addend));
            assertArrayEquals(expected, target.toBytes());
            assertEquals(capacities[i], ((long[]) scratch.get(target)).length);
            MutableBinary1280 mixed = MutableBinary1280.of(three.toBytes());
            Binary<?> mixedAddend = i == 3 ? mixed : addends[i];
            assertSame(mixed, mixed.fmaAssign(four, mixedAddend));
            assertArrayEquals(expected, mixed.toBytes());
            assertEquals(capacities[i], ((long[]) scratch.get(mixed)).length);
        }

        Binary1280 dense = normal(false, 0, BigInteger.ONE), tail = power(-2 * PRECISION);
        MutableBinary1280 target = MutableBinary1280.of(dense);
        assertArrayEquals(fmaReference(dense, dense, tail).toBytes(),
                target.fmaAssign(target, MutableBinary1280.of(tail)).toBytes());
        long[] wide = (long[]) scratch.get(target);
        assertEquals(139, wide.length);
        Arrays.fill(wide, -1);
        assertEquals(MutableBinary1280.of(12),
                target.set(3).fmaAssign(MutableBinary1280.of(4), MutableBinary1280.of(0)));
        assertSame(wide, scratch.get(target));
    }

    @Test
    void farRemaindersUseIndependentModularReferenceIncludingIeeeParity() {
        BigInteger one = BigInteger.ONE, hidden = one.shiftLeft(FRACTION_BITS);
        Binary1280[] divisors = {Binary1280.MIN_VALUE, fromRaw(one.shiftLeft(40)),
                fromRaw(one.setBit(62)), normal(false, EMIN, one.setBit(12))};
        MutableBinary1280 target = MutableBinary1280.of(0);
        for (Binary1280 b : divisors) {
            Dyadic y = decode(b);
            for (boolean negative : new boolean[] {false, true}) {
                for (int exponent : new int[] {EMIN + PRECISION, EMIN + PRECISION + 1, EMAX - 1}) {
                    Binary1280 a = normal(negative, exponent, hidden.subtract(one));
                    Dyadic x = decode(a);
                    BigInteger d = y.magnitude(), m = d.shiftLeft(1);
                    BigInteger parityResidue = x.magnitude().multiply(
                            BigInteger.TWO.modPow(BigInteger.valueOf(x.scale() - y.scale()), m)).mod(m);
                    boolean odd = parityResidue.compareTo(d) >= 0;
                    BigInteger r = odd ? parityResidue.subtract(d) : parityResidue;
                    int half = r.shiftLeft(1).compareTo(d);
                    boolean reverse = half > 0 || half == 0 && odd;
                    Binary1280 ieee = round(negative ^ reverse, reverse ? d.subtract(r) : r, one, y.scale());
                    MutableBinary1280 other = MutableBinary1280.of(b);
                    byte[] expected = Binary1280Reference.remainder(a, b).toBytes();
                    assertArrayEquals(expected, target.set(a).remainder(other).toBytes());
                    assertArrayEquals(expected, target.remainderAssign(other).toBytes());
                    assertArrayEquals(ieee.toBytes(), MutableBinary1280.ieeeRemainder(target.set(a), other).toBytes());
                    assertArrayEquals(ieee.toBytes(), target.ieeeRemainderAssign(other).toBytes());
                }
            }
        }
    }

    @Test
    void alignedAdditionAndShortProductsMatchIndependentRounding() {
        BigInteger one = BigInteger.ONE;
        BigInteger allFraction = one.shiftLeft(FRACTION_BITS).subtract(one);
        Binary1280[] values = {normal(false, EMIN + 1, allFraction), Binary1280.MIN_NORMAL,
                Binary1280.MIN_NORMAL.nextDown(), Binary1280.MIN_VALUE, power(0),
                normal(false, 0, one.shiftLeft(64)), normal(false, 0, allFraction),
                power(-(PRECISION + 1)), power(-(PRECISION + 1)).nextUp()};
        MutableBinary1280 target = MutableBinary1280.of(0);
        for (Binary1280 a : values) {
            for (Binary1280 b : values) {
                MutableBinary1280 other = MutableBinary1280.of(b);
                byte[] sum = Binary1280Reference.add(a, b).toBytes();
                byte[] difference = Binary1280Reference.add(a, b.negate()).toBytes();
                assertArrayEquals(sum, target.set(a).add(other).toBytes());
                assertArrayEquals(sum, target.addAssign(other).toBytes());
                assertArrayEquals(difference, target.set(a).subtract(other).toBytes());
                assertArrayEquals(difference, target.subtractAssign(other).toBytes());
                assertArrayEquals(b.toBytes(), other.toBytes());
            }
        }
        for (Binary1280 b : new Binary1280[] {power(-1), power(-FRACTION_BITS - 1), power(-FRACTION_BITS - 2)}) {
            MutableBinary1280 other = MutableBinary1280.of(b);
            byte[] expected = Binary1280Reference.multiply(Binary1280.MIN_NORMAL, b).toBytes();
            assertArrayEquals(expected, target.set(Binary1280.MIN_NORMAL).multiply(other).toBytes());
            assertArrayEquals(expected, target.multiplyAssign(other).toBytes());
        }
    }

    @Test
    void rawEncodingRoundTripsEverySingleBitAndDoesNotAliasInput() {
        byte[] bytes = new byte[160];
        for (int bit = 0; bit < 1280; bit++) {
            Arrays.fill(bytes, (byte) 0);
            bytes[bit >>> 3] = (byte) (1 << (7 - (bit & 7)));
            MutableBinary1280 value = MutableBinary1280.of(bytes);
            assertArrayEquals(bytes, value.toBytes(), "bit " + bit);
            bytes[bit >>> 3] = 0;
            assertNotEquals(0, value.toBytes()[bit >>> 3], "bit " + bit);
        }
    }

    @Test
    void copyAndSnapshotPreserveRawNaNAndAreIndependent() {
        byte[] raw = Binary1280.NaN.toBytes();
        raw[0] |= (byte) 0x80;
        raw[3] &= (byte) ~4;
        raw[159] = 0x35;
        MutableBinary1280 value = MutableBinary1280.of(raw);
        assertTrue(value.isNaN());
        MutableBinary1280 copy = value.copy();
        Binary1280 immutable = value.toImmutable();
        assertArrayEquals(raw, copy.toBytes());
        assertArrayEquals(raw, immutable.toBytes());

        value.set(4);
        assertArrayEquals(raw, copy.toBytes());
        assertArrayEquals(raw, immutable.toBytes());
        value.set(copy);
        assertArrayEquals(Binary1280.NaN.toBytes(), value.toBytes());
    }

    @Test
    void factoriesAndAssignmentsRoundPrimitiveAndIntegerInputsExactly() {
        for (long value : new long[] {0, 1, -1, Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertArrayEquals(Binary1280.of(value).toBytes(), MutableBinary1280.of(value).toBytes());
        }
        for (float value : new float[] {0, -0.0f, 1, -1, Float.MIN_VALUE, Float.MAX_VALUE,
                Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN}) {
            assertArrayEquals(Binary1280.of(value).toBytes(), MutableBinary1280.of(value).toBytes());
        }
        for (double value : new double[] {0, -0.0, 1, -1, Double.MIN_VALUE, Double.MAX_VALUE,
                Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN}) {
            assertArrayEquals(Binary1280.of(value).toBytes(), MutableBinary1280.of(value).toBytes());
        }
        for (long value : new long[] {0, 1, -1, Long.MIN_VALUE, Long.MAX_VALUE}) {
            assertArrayEquals(Binary1280.of(value).toBytes(),
                    MutableBinary1280.of(love.crysh.long2.integrals.Int256.of(value)).toBytes());
        }
        assertArrayEquals(Binary1280.of("-.125e+2").toBytes(), MutableBinary1280.of("-.125e+2").toBytes());
        assertTrue(MutableBinary1280.isValid("NaN"));
        assertFalse(MutableBinary1280.isValid(" NaN"));
    }

    @Test
    void inPlaceArithmeticMatchesImmutableOperationsAndRetainsAliases() {
        Random random = new Random(0x1280_51L);
        for (int i = 0; i < 120; i++) {
            Binary1280 a = finite(random);
            Binary1280 b = finite(random);
            MutableBinary1280 left = MutableBinary1280.of(a.toBytes());
            MutableBinary1280 right = MutableBinary1280.of(b.toBytes());
            byte[] rightBefore = right.toBytes();

            assertSame(left, left.addAssign(right));
            assertArrayEquals(add(a, b).toBytes(), left.toBytes(), "add " + i);

            left.setRawBytes(a.toBytes()).subtractAssign(right);
            assertArrayEquals(add(a, b.negate()).toBytes(), left.toBytes(), "subtract " + i);
            left.setRawBytes(a.toBytes()).multiplyAssign(right);
            assertArrayEquals(multiply(a, b).toBytes(), left.toBytes(), "multiply " + i);
            left.setRawBytes(a.toBytes()).divideAssign(right);
            assertArrayEquals(divide(a, b).toBytes(), left.toBytes(), "divide " + i);
            left.setRawBytes(a.toBytes()).remainderAssign(right);
            assertArrayEquals(remainder(a, b).toBytes(), left.toBytes(), "remainder " + i);
            left.setRawBytes(a.toBytes()).ieeeRemainderAssign(right);
            assertArrayEquals(ieeeReference(a, b).toBytes(), left.toBytes(), "ieee remainder " + i);
            assertArrayEquals(rightBefore, right.toBytes());
        }
    }

    @Test
    void aliasingFmaAndUnaryOperationsMatchTheReferenceImplementation() {
        assertArrayEquals(Binary1280.of(2).toBytes(),
                MutableBinary1280.sqrt(MutableBinary1280.of(4)).toBytes(), "sqrt(4)");
        Random random = new Random(0xF_A1280L);
        for (int i = 0; i < 24; i++) {
            Binary1280 a = finite(random);
            Binary1280 b = finite(random);
            Binary1280 c = finite(random);
            MutableBinary1280 mutableA = MutableBinary1280.of(a.toBytes());
            MutableBinary1280 mutableB = MutableBinary1280.of(b.toBytes());
            MutableBinary1280 mutableC = MutableBinary1280.of(c.toBytes());
            assertSame(mutableA, mutableA.fmaAssign(mutableB, mutableC));
            assertArrayEquals(fmaReference(a, b, c).toBytes(), mutableA.toBytes(), "fma " + i);

            MutableBinary1280 root = MutableBinary1280.of(a.toBytes());
            assertSame(root, root.sqrtAssign());
            assertArrayEquals(sqrtReference(a).toBytes(), root.toBytes(), "sqrt " + i);

            MutableBinary1280 scale = MutableBinary1280.of(a.toBytes());
            assertSame(scale, scale.scalbAssign(i - 12));
            assertArrayEquals(Binary1280.scalb(a, i - 12).toBytes(), scale.toBytes(), "scalb " + i);

            assertArrayEquals(a.negate().toBytes(), MutableBinary1280.of(a.toBytes()).negate().toBytes());
            assertArrayEquals(Binary1280.abs(a).toBytes(), Long2Math.abs(MutableBinary1280.of(a.toBytes())).toBytes());
        }
        for (int aliases = 0; aliases < 4; aliases++) {
            Binary1280 a = Binary1280.of(3), b = Binary1280.of(-4);
            MutableBinary1280 x = MutableBinary1280.of(a), y = MutableBinary1280.of(b);
            assertSame(x, x.fmaAssign((aliases & 1) != 0 ? x : y, (aliases & 2) != 0 ? x : y));
            assertArrayEquals(fmaReference(a, (aliases & 1) != 0 ? a : b, (aliases & 2) != 0 ? a : b)
                    .toBytes(), x.toBytes());
            assertArrayEquals(b.toBytes(), y.toBytes());
        }
    }

    @Test
    void pureSquareRootMatchesAssignWithoutChangingItsInput() {
        Random random = new Random(0x5_1280L);
        Binary1280[] edges = {
                Binary1280.NEGATIVE_ZERO, Binary1280.ZERO, Binary1280.POSITIVE_INFINITY,
                Binary1280.NEGATIVE_INFINITY, Binary1280.NaN, Binary1280.MIN_VALUE,
                Binary1280.MIN_NORMAL, Binary1280.MAX_VALUE
        };
        Binary1280[] values = Arrays.copyOf(edges, edges.length + 32);
        for (int i = edges.length; i < values.length; i++) {
            values[i] = finite(random);
        }
        for (Binary1280 value : values) {
            MutableBinary1280 input = MutableBinary1280.of(value.toBytes());
            byte[] before = input.toBytes();
            MutableBinary1280 result = MutableBinary1280.sqrt(input);
            assertNotSame(input, result);
            assertArrayEquals(Binary1280.sqrt(value).toBytes(), result.toBytes());
            assertArrayEquals(before, input.toBytes());
        }
    }

    @Test
    void sqrtAssignDenseAndSubnormalMatchesReferenceWithDirtyReusableWorkspace() throws ReflectiveOperationException {
        var workspaceField = MutableBinary1280.class.getDeclaredField("workspace");
        workspaceField.setAccessible(true);
        Random random = new Random(0x5_1281L);
        MutableBinary1280 target = MutableBinary1280.of(0);
        long[] workspace = null;

        for (int i = 0; i < 64; i++) {
            Binary1280 input;
            if ((i & 1) == 0) {
                int exponent = random.nextInt(-1000, 1001);
                BigInteger fraction = new BigInteger(FRACTION_BITS, random).setBit(0);
                input = normal(false, exponent, fraction);
            } else {
                int width = 1 + random.nextInt(FRACTION_BITS);
                input = fromRaw(new BigInteger(width, random).setBit(width - 1).setBit(0));
            }

            assertSame(target, target.set(input).sqrtAssign());
            assertArrayEquals(sqrtReference(input).toBytes(), target.toBytes(), "sqrt case " + i);
            long[] currentWorkspace = (long[]) workspaceField.get(target);
            assertEquals(4 * WORDS, currentWorkspace.length);
            if (workspace == null) {
                workspace = currentWorkspace;
            } else {
                assertSame(workspace, currentWorkspace);
            }
            Arrays.fill(currentWorkspace, -1L);
        }
    }

    @Test
    void failureAndSelfAssignmentPreserveTheRequiredRawState() {
        MutableBinary1280 value = MutableBinary1280.of(3.5);
        byte[] before = value.toBytes();
        assertThrows(IllegalArgumentException.class, () -> value.setRawBytes(new byte[159]));
        assertArrayEquals(before, value.toBytes());
        assertThrows(NumberFormatException.class, () -> value.setText("3..5"));
        assertArrayEquals(before, value.toBytes());
        assertThrows(NullPointerException.class, () -> value.fmaAssign(null, value));
        assertArrayEquals(before, value.toBytes());

        assertSame(value, value.addAssign(value));
        assertArrayEquals(Binary1280.of(7).toBytes(), value.toBytes());
        value.setRawBytes(Binary1280.fromRawBits(0x7fff_fffc_0000_0000L, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 9).toBytes());
        assertSame(value, value.set(value));
        assertArrayEquals(Binary1280.NaN.toBytes(), value.toBytes());
    }

    @Test
    void long2MathDispatchesMutableOperandsWithoutMixingImplementations() {
        MutableBinary1280 a = MutableBinary1280.of(5);
        MutableBinary1280 b = MutableBinary1280.of(2);
        assertInstanceOf(MutableBinary1280.class, Long2Math.ieeeRemainder(a, b));
        assertArrayEquals(Binary1280.ieeeRemainder(Binary1280.of(5), Binary1280.of(2)).toBytes(),
                Long2Math.ieeeRemainder(a, b).toBytes());
        Binary<?> left = a, right = b;
        assertEquals(Long2Math.sqrt(a), Long2Math.sqrt(left));
        assertEquals(Long2Math.abs(a), Long2Math.abs(left));
        assertEquals(Long2Math.scalb(a, 10), Long2Math.scalb(left, 10));
        assertEquals(Long2Math.ieeeRemainder(a, b), Long2Math.ieeeRemainder(left, right));
        assertEquals(Long2Math.fma(a, b, a), Long2Math.fma(left, right, left));
        assertThrows(IllegalArgumentException.class, () -> Long2Math.fma(
                a, b, Binary1280.of(1)));
        assertThrows(IllegalArgumentException.class,
                () -> Long2Math.ieeeRemainder(a, Binary1280.of(2)));
    }

    @Test
    void handlesExponentBoundariesAndReusesDirtyScratch() {
        MutableBinary1280 target = MutableBinary1280.of(0);
        Random random = new Random(0xabc_1280L);
        for (int e : new int[] {EMIN, EMIN + 1, -1253, -1252, -1, 0, 1, 1251, 1252, 2505, EMAX}) {
            Binary1280 a = normal(false, e, new BigInteger(1251, random));
            for (Binary1280 b : new Binary1280[] {Binary1280.of(7), Binary1280.MIN_NORMAL,
                    fromRaw(BigInteger.ONE.shiftLeft(63).add(BigInteger.ONE)), Binary1280.MIN_VALUE,
                    normal(false, 0, new BigInteger(1251, random))}) {
                MutableBinary1280 right = MutableBinary1280.of(b);
                Arrays.fill(target.workspace(240), -1L);
                assertSame(target, target.set(a).divideAssign(right));
                assertArrayEquals(divide(a, b).toBytes(), target.toBytes(), "divide at exponent " + e);
                Arrays.fill(target.workspace(240), -1L);
                assertSame(target, target.set(a).remainderAssign(right));
                assertArrayEquals(remainder(a, b).toBytes(), target.toBytes(), "remainder at exponent " + e);
                Arrays.fill(target.workspace(240), -1L);
                assertSame(target, target.set(a).ieeeRemainderAssign(right));
                assertArrayEquals(ieeeReference(a, b).toBytes(), target.toBytes(), "IEEE remainder at exponent " + e);
                assertArrayEquals(b.toBytes(), right.toBytes());
                assertArrayEquals(multiply(a, b).toBytes(), target.set(a).multiplyAssign(right).toBytes());
            }
            assertArrayEquals(sqrtReference(a).toBytes(), target.set(a).sqrtAssign().toBytes());
        }
        Binary1280 one = Binary1280.ONE;
        Binary1280[] edges = {Binary1280.NEGATIVE_INFINITY, Binary1280.POSITIVE_INFINITY, Binary1280.MAX_VALUE,
                Binary1280.MAX_VALUE.negate(), Binary1280.NaN, Binary1280.MIN_VALUE,
                Binary1280.MIN_VALUE.negate(), Binary1280.NEGATIVE_ZERO, Binary1280.ZERO, one};
        for (Binary1280 edge : edges) {
            assertArrayEquals(edge.nextUp().toBytes(), target.set(edge).nextUpAssign().toBytes());
            assertArrayEquals(edge.nextDown().toBytes(), target.set(edge).nextDownAssign().toBytes());
            assertArrayEquals(edge.ulp().toBytes(), target.set(edge).ulp().toBytes());
            assertArrayEquals(Binary1280.scalb(edge, Long.MIN_VALUE).toBytes(),
                    target.set(edge).scalbAssign(Long.MIN_VALUE).toBytes());
            assertArrayEquals(Binary1280.scalb(edge, Long.MAX_VALUE).toBytes(),
                    target.set(edge).scalbAssign(Long.MAX_VALUE).toBytes());
        }
        for (Binary1280 b : new Binary1280[] {power(-1253), power(-1253).nextUp()}) {
            assertArrayEquals(add(one, b.negate()).toBytes(), target.set(one)
                    .subtractAssign(MutableBinary1280.of(b)).toBytes());
        }
        Binary1280 wide = normal(false, 0, BigInteger.ONE);
        Binary1280 mid = Binary1280.of(1.5);
        for (int distance : new int[] {1253, 2504, 2505, 2506}) {
            for (Binary1280 tail : new Binary1280[] {power(-distance), power(-distance).negate()}) {
                assertArrayEquals(fmaReference(wide, mid, tail).toBytes(),
                        target.set(wide).fmaAssign(MutableBinary1280.of(mid), MutableBinary1280.of(tail)).toBytes());
            }
        }
        Binary1280 high = power(EMAX);
        assertArrayEquals(fmaReference(high, mid, high.negate()).toBytes(),
                target.set(high).fmaAssign(MutableBinary1280.of(mid), MutableBinary1280.of(high.negate())).toBytes());
    }

    @Test
    void foreignGettersCannotMutateDuringConversionAndFailuresLeaveBitsUntouched() {
        MutableBinary1280 target = MutableBinary1280.of(-3);
        byte[] before = target.toBytes();
        Binary<?> value = (Binary<?>) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Binary.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isNaN", "isInfinite", "isZero", "signBit" -> false;
                    case "format" -> new Binary.Format(2048, -1, 1);
                    case "scaleExponent" -> -2047L;
                    case "getSignificandLong" -> {
                        assertArrayEquals(before, target.toBytes());
                        assertEquals(-3L, target.toLong());
                        yield target.set(42).toLong();
                    }
                    default -> throw new AssertionError(method);
                });
        assertThrows(IllegalStateException.class, () -> target.set(value));
        assertArrayEquals(before, target.toBytes());
        Integral<?> integer = (Integral<?>) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Integral.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isNegative" -> false;
                    case "bitLength" -> 128;
                    case "format" -> new Integral.Format(192);
                    case "getLong" -> {
                        if ((int) args[0] == 2) {
                            yield 7L;
                        }
                        throw new ArithmeticException("read failed");
                    }
                    default -> throw new AssertionError(method);
                });
        assertThrows(ArithmeticException.class, () -> target.set(integer));
        assertArrayEquals(before, target.toBytes());
        assertSame(target, target.set(42));
    }

    @Test
    void pureResultsAreIndependentAndHaveNoRetainedScratch() throws ReflectiveOperationException {
        MutableBinary1280 a = MutableBinary1280.of(5), b = MutableBinary1280.of(2);
        var workspace = MutableBinary1280.class.getDeclaredField("workspace");
        workspace.setAccessible(true);
        for (MutableBinary1280 result : new MutableBinary1280[] {a.copy(), a.add(b), a.subtract(b), a.multiply(b),
                a.divide(b), a.remainder(b), a.negate(), a.ulp(), a.nextUp(), a.nextDown(),
                MutableBinary1280.abs(a), MutableBinary1280.scalb(a, 7), MutableBinary1280.sqrt(a),
                MutableBinary1280.ieeeRemainder(a, b), MutableBinary1280.fma(a, b, a)}) {
            assertNotSame(a, result);
            assertNotSame(b, result);
            assertNull(workspace.get(result));
            result.set(196);
        }
        assertNull(workspace.get(a));
        assertNull(workspace.get(b));
        assertEquals(5L, a.toLong());
        assertEquals(2L, b.toLong());
    }

    @Test
    void shortProductAndExactCancellationDoNotInitializeScratch() throws ReflectiveOperationException {
        var workspace = MutableBinary1280.class.getDeclaredField("workspace");
        workspace.setAccessible(true);
        MutableBinary1280 value = MutableBinary1280.of(17), other = MutableBinary1280.of(-29);
        assertSame(value, value.multiplyAssign(other));
        assertArrayEquals(Binary1280.of(-493).toBytes(), value.toBytes());
        assertNull(workspace.get(value));

        assertSame(value, value.subtractAssign(value));
        assertArrayEquals(Binary1280.ZERO.toBytes(), value.toBytes());
        assertNull(workspace.get(value));

        value.set(Binary1280.ONE.nextUp());
        assertSame(value, value.subtractAssign(MutableBinary1280.of(1)));
        assertArrayEquals(power(-FRACTION_BITS).toBytes(), value.toBytes());
        assertNull(workspace.get(value));
    }

    @Test
    void dyadicRoundingReadsGuardAndStickyBeforeOverwritingTheSource() {
        BigInteger one = BigInteger.ONE;
        BigInteger midpoint = one.shiftLeft(PRECISION + 63).setBit(63);
        BigInteger[] magnitudes = {one.shiftLeft(62).setBit(1), midpoint, midpoint.setBit(0),
                midpoint.setBit(64), one.shiftLeft(PRECISION + 64).subtract(one), one};
        long[] scales = {-100, -PRECISION - 63L, -PRECISION - 63L, -PRECISION - 63L,
                EMAX - PRECISION - 63L, QMIN - 1L};
        for (int i = 0; i < magnitudes.length; i++) {
            BigInteger magnitude = magnitudes[i];
            for (boolean negative : new boolean[] {false, true}) {
                long[] words = new long[48];
                Arrays.fill(words, 0xdead_beefL);
                int source = 3, length = (magnitude.bitLength() + 63) >>> 6;
                for (int j = 0; j < length; j++) {
                    words[source + j] = magnitude.shiftRight(64 * j).longValue();
                }
                for (int destination : new int[] {source, 26}) {
                    long[] work = words.clone();
                    Binary1280Rounding.roundDyadicInto(
                            negative, work, source, length, scales[i], 0, work, destination);
                    MutableBinary1280 rounded = MutableBinary1280.empty();
                    rounded.writeWords(work, destination);
                    assertArrayEquals(round(negative, magnitude, one, scales[i]).toBytes(),
                            rounded.toBytes(), "rounding case " + i);
                }
            }
        }
    }

    @Test
    void decimalAndPrimitiveObservationsRoundWithoutAnImmutableSnapshot() {
        for (String text : new String[] {"-0", "NaN", "-Infinity", "1.5", "1.23456789e-100",
                "2.0e-40403938", "3.0e40403562"}) {
            MutableBinary1280 target = MutableBinary1280.of(text);
            Binary1280 expected = Binary1280.of(text);
            assertArrayEquals(expected.toBytes(), target.toBytes());
            assertEquals(expected.toScientificString(), target.toScientificString());
            assertEquals(expected.toScientificString(17), target.toScientificString(17));
            assertEquals(expected.toLong(), target.toLong());
            assertEquals(expected.toInt(), target.toInt());
            assertEquals(Float.floatToIntBits(expected.toFloat()), Float.floatToIntBits(target.toFloat()));
            assertEquals(Double.doubleToLongBits(expected.toDouble()), Double.doubleToLongBits(target.toDouble()));
        }
        Binary1280 midpoint = Binary1280.ONE.add(power(-24)).add(power(-900));
        assertEquals(Math.nextUp(1f), MutableBinary1280.of(midpoint).toFloat());
    }

    @Test
    void foreignSignificandReadsTheDiscardedTailOnlyWhenItCanBreakATie() {
        int precision = 4096;
        int scale = -(precision - 1);
        BigInteger half = BigInteger.ONE.shiftLeft(precision - 1)
                .setBit(precision - 1 - PRECISION);
        BigInteger oddHalf = half.setBit(precision - PRECISION);
        for (BigInteger magnitude : new BigInteger[] {half, half.setBit(0), oddHalf}) {
            boolean[] readLow = {false};
            Binary<?> input = (Binary<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] {Binary.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "isNaN", "isInfinite", "isZero", "signBit" -> false;
                        case "format" -> new Binary.Format(precision, -1, 1);
                        case "scaleExponent" -> (long) scale;
                        case "getSignificandLong" -> {
                            int index = (int) args[0];
                            readLow[0] |= index == precision / 64 - 1;
                            yield magnitude.shiftRight(precision - 64 * (index + 1)).longValue();
                        }
                        default -> throw new AssertionError(method);
                    });
            assertArrayEquals(round(false, magnitude, BigInteger.ONE, scale).toBytes(),
                    MutableBinary1280.of(input).toBytes());
            assertEquals(magnitude != oddHalf, readLow[0]);
        }
    }

    @Test
    void convertsWideTwosComplementAndHonorsBothComparisonContracts() {
        int width = 2048;
        BigInteger high = BigInteger.ONE.shiftLeft(width - 2);
        BigInteger halfway = high.setBit(width - 2 - PRECISION);
        for (BigInteger value : new BigInteger[] {high.negate().shiftLeft(1), halfway, halfway.negate(),
                halfway.setBit(1), halfway.setBit(1).negate()}) {
            Integral<?> input = (Integral<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] {Integral.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "isNegative" -> value.signum() < 0;
                        case "bitLength" -> value.bitLength();
                        case "format" -> new Integral.Format(width);
                        case "getLong" -> value.shiftRight(width - 64 * ((int) args[0] + 1)).longValue();
                        default -> throw new AssertionError(method);
                    });
            assertArrayEquals(round(value.signum() < 0, value.abs(), BigInteger.ONE, 0).toBytes(),
                    MutableBinary1280.of(input).toBytes());
        }
        var negativeZero = MutableBinary1280.of(-0.0);
        var zero = MutableBinary1280.of(0);
        assertEquals(Binary.Comparison.EQUAL, negativeZero.compareNumerically(zero));
        assertTrue(negativeZero.compareTo(zero) < 0);
        assertNotEquals(negativeZero, zero);
        assertNotEquals(Binary1280.ZERO, zero);

        var nan = MutableBinary1280.of(Double.NaN);
        byte[] payload = Binary1280.NEGATIVE_INFINITY.toBytes();
        payload[159] = 1;
        var signaling = MutableBinary1280.of(payload);
        assertEquals(0, nan.compareTo(signaling));
        assertEquals(Binary.Comparison.UNORDERED, nan.compareNumerically(signaling));
        assertEquals(nan, signaling);
        assertEquals(nan.hashCode(), signaling.hashCode());
    }

    private static Binary1280 ieeeReference(Binary1280 a, Binary1280 b) {
        Dyadic x = decode(a), y = decode(b);
        long shift = x.scale() - y.scale();
        if (shift < -1253) {
            return a;
        }
        BigInteger divisor = y.magnitude().shiftLeft((int) Math.max(-shift, 0));
        BigInteger modulus = divisor.shiftLeft(1);
        BigInteger value = shift < 0 ? x.magnitude()
                : x.magnitude().multiply(BigInteger.TWO.modPow(BigInteger.valueOf(shift), modulus)).mod(modulus);
        BigInteger[] qr = value.divideAndRemainder(divisor);
        int half = qr[1].shiftLeft(1).compareTo(divisor);
        BigInteger residue = half > 0 || half == 0 && qr[0].testBit(0) ? qr[1].subtract(divisor) : qr[1];
        return round(x.negative() ^ (residue.signum() < 0), residue.abs(), BigInteger.ONE,
                Math.min(x.scale(), y.scale()));
    }

    private static Binary1280 fmaReference(Binary1280 a, Binary1280 b, Binary1280 c) {
        Dyadic x = decode(a), y = decode(b);
        return sum(new Dyadic(x.negative() ^ y.negative(), x.magnitude().multiply(y.magnitude()),
                x.scale() + y.scale()), decode(c));
    }

    private static Binary1280 sqrtReference(Binary1280 value) {
        if (value.signBit()) {
            return value.isZero() ? value : Binary1280.NaN;
        }
        Dyadic input = decode(value);
        long quantum = Math.floorDiv(input.scale() + input.magnitude().bitLength() - 1, 2) - FRACTION_BITS;
        BigInteger radicand = input.magnitude().shiftLeft((int) (input.scale() - 2 * quantum));
        BigInteger[] root = radicand.sqrtAndRemainder();
        BigInteger rounded = root[1].compareTo(root[0]) > 0 ? root[0].add(BigInteger.ONE) : root[0];
        return round(false, rounded, BigInteger.ONE, quantum);
    }

    private static Binary1280 finite(Random random) {
        int exponent = random.nextInt(-400, 401);
        BigInteger fraction = new BigInteger(1251, random);
        boolean negative = random.nextBoolean();
        BigInteger significand = BigInteger.ONE.shiftLeft(1251).or(fraction);
        Binary1280 result = Binary1280Reference.round(
                negative, significand, BigInteger.ONE, exponent - 1251L);
        assertTrue(result.isFinite());
        return result;
    }

}
