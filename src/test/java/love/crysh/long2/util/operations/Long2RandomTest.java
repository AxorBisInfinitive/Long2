package love.crysh.long2.util.operations;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.function.Function;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;
import love.crysh.long2.binaries.binary256.Binary256;
import love.crysh.long2.binaries.binary640.Binary640;
import love.crysh.long2.util.interfaces.Binary;

class Long2RandomTest {
    @Test
    void constructorRequiresSourceWithoutDrawingBytes() {
        assertThrows(NullPointerException.class, () -> new Long2Random(null));
        ScriptedSource source = new ScriptedSource();
        new Long2Random(source);
        source.assertExhausted();
    }

    @Test
    void rawSamplesPreserveEveryEncodingBit() {
        assertRawSamples(Long2Random::nextRawBinary256, Binary256.MIN_VALUE,
                Binary256.POSITIVE_INFINITY, Binary256.NaN, 32);
        assertRawSamples(Long2Random::nextRawBinary640, Binary640.MIN_VALUE,
                Binary640.POSITIVE_INFINITY, Binary640.NaN, 80);

        byte[][] patterns = rawPatterns(Binary1280.MIN_VALUE, Binary1280.POSITIVE_INFINITY, Binary1280.NaN, 160);
        assertRawSamples(Long2Random::nextRawBinary1280, patterns);
        assertRawSamples(Long2Random::nextRawMutableBinary1280, patterns);
    }

    @Test
    void rawMutableSamplesAreIndependent() {
        byte[] bits = Binary1280.NEGATIVE_ZERO.toBytes();
        ScriptedSource source = new ScriptedSource(bits, bits);
        Long2Random random = new Long2Random(source);
        MutableBinary1280 first = random.nextRawMutableBinary1280();
        MutableBinary1280 second = random.nextRawMutableBinary1280();

        assertNotSame(first, second);
        first.set(1L);
        assertArrayEquals(bits, second.toBytes());
        source.assertExhausted();
    }

    @Test
    void numericGridEndpointsAndDiscardedBits() {
        assertGridEndpoints(Long2Random::nextBinary256, Binary256.ONE, Binary256.ONE.nextDown());
        assertGridEndpoints(Long2Random::nextBinary640, Binary640.ONE, Binary640.ONE.nextDown());
        assertGridEndpoints(Long2Random::nextBinary1280, Binary1280.ONE, Binary1280.ONE.nextDown());
    }

    @Test
    void numericGridUsesAllPrecisionBitsAndNormalizesAcrossBytes() {
        assertNormalization(Long2Random::nextBinary256, Binary256.ONE);
        assertNormalization(Long2Random::nextBinary640, Binary640.ONE);
        assertNormalization(Long2Random::nextBinary1280, Binary1280.ONE);
    }

    @Test
    void numericMutableSamplesMatchImmutableSamplesAndAreIndependent() {
        byte[][] patterns = {new byte[160], gridInput(BigInteger.ONE, 160), new byte[160]};
        Arrays.fill(patterns[2], (byte) -1);
        ScriptedSource immutableSource = new ScriptedSource(patterns);
        ScriptedSource mutableSource = new ScriptedSource(patterns);
        Long2Random immutableRandom = new Long2Random(immutableSource);
        Long2Random mutableRandom = new Long2Random(mutableSource);

        MutableBinary1280 zero = mutableRandom.nextMutableBinary1280();
        MutableBinary1280 smallest = mutableRandom.nextMutableBinary1280();
        MutableBinary1280 largest = mutableRandom.nextMutableBinary1280();
        assertArrayEquals(immutableRandom.nextBinary1280().toBytes(), zero.toBytes());
        assertArrayEquals(immutableRandom.nextBinary1280().toBytes(), smallest.toBytes());
        byte[] largestBits = immutableRandom.nextBinary1280().toBytes();
        assertArrayEquals(largestBits, largest.toBytes());
        assertNotSame(zero, smallest);
        assertNotSame(smallest, largest);
        smallest.set(2L);
        assertArrayEquals(Binary1280.ZERO.toBytes(), zero.toBytes());
        assertArrayEquals(largestBits, largest.toBytes());
        immutableSource.assertExhausted();
        mutableSource.assertExhausted();
    }

    @Test
    void mixedCallsConsumeOneSampleOfTheRequestedWidthInOrder() {
        byte[] raw256 = Binary256.NEGATIVE_ZERO.toBytes();
        byte[] grid1280 = gridInput(BigInteger.ONE.shiftLeft(Binary1280.FORMAT.precision() - 1), 160);
        byte[] raw1280 = Binary1280.NEGATIVE_INFINITY.toBytes();
        byte[] grid640 = new byte[80];
        Arrays.fill(grid640, (byte) -1);
        ScriptedSource source = new ScriptedSource(raw256, grid1280, raw1280, grid640);
        Long2Random random = new Long2Random(source);

        assertArrayEquals(raw256, random.nextRawBinary256().toBytes());
        assertEquals(Binary1280.of(0.5), random.nextBinary1280());
        assertArrayEquals(raw1280, random.nextRawMutableBinary1280().toBytes());
        assertEquals(Binary640.ONE.nextDown(), random.nextBinary640());
        source.assertExhausted();
    }

    private static void assertGridEndpoints(Function<Long2Random, ? extends Binary<?>> sample,
            Binary<?> one, Binary<?> belowOne) {
        int precision = one.format().precision();
        int bytes = one.toBytes().length;
        BigInteger half = BigInteger.ONE.shiftLeft(precision - 1);
        BigInteger gridMask = half.shiftLeft(1).subtract(BigInteger.ONE);
        BigInteger discarded = BigInteger.ONE.shiftLeft(bytes * Byte.SIZE).subtract(BigInteger.ONE).xor(gridMask);
        BigInteger[] inputs = {BigInteger.ZERO, discarded, BigInteger.ONE, half.subtract(BigInteger.ONE),
                half, half.add(BigInteger.ONE), discarded.or(half.add(BigInteger.ONE)), gridMask};
        byte[][] patterns = Arrays.stream(inputs).map(input -> gridInput(input, bytes)).toArray(byte[][]::new);
        ScriptedSource source = new ScriptedSource(patterns);
        Long2Random random = new Long2Random(source);

        for (int i = 0; i < inputs.length; i++) {
            Binary<?> actual = sample.apply(random);
            BigInteger k = inputs[i].and(gridMask);
            assertGridPoint(k, precision, one, actual);
            if (k.equals(gridMask)) {
                assertArrayEquals(belowOne.toBytes(), actual.toBytes());
            }
        }
        source.assertExhausted();
    }

    private static void assertNormalization(Function<Long2Random, ? extends Binary<?>> sample, Binary<?> one) {
        int precision = one.format().precision();
        int bytes = one.toBytes().length;
        for (int bit = 0; bit < precision; bit++) {
            assertGridSample(sample, one, bytes, BigInteger.ONE.shiftLeft(bit));
        }
        BigInteger pattern = new BigInteger("9528a702fdd307a9825b", 16);
        for (int shift : new int[] {0, 1, 7, 8, 9, 63, 64, 65}) {
            BigInteger k = BigInteger.ONE.shiftLeft(precision - shift - 1)
                    .or(pattern.shiftLeft(83)).or(pattern);
            assertGridSample(sample, one, bytes, k);
        }
    }

    private static void assertGridSample(Function<Long2Random, ? extends Binary<?>> sample,
            Binary<?> one, int bytes, BigInteger k) {
        ScriptedSource source = new ScriptedSource(gridInput(k, bytes));
        assertGridPoint(k, one.format().precision(), one, sample.apply(new Long2Random(source)));
        source.assertExhausted();
    }

    private static void assertGridPoint(BigInteger k, int precision, Binary<?> one, Binary<?> actual) {
        assertEquals(one.format(), actual.format());
        assertFalse(actual.signBit());
        if (k.signum() == 0) {
            assertArrayEquals(new byte[one.toBytes().length], actual.toBytes());
            return;
        }
        assertTrue(actual.isNormal());
        assertEquals(Binary.Comparison.LESS, actual.compareNumerically(one));

        int words = (precision + Long.SIZE - 1) / Long.SIZE;
        BigInteger significand = BigInteger.ZERO;
        for (int i = 0; i < words; i++) {
            long word = actual.getSignificandLong(i);
            BigInteger unsignedWord = BigInteger.valueOf(word >>> 1).shiftLeft(1)
                    .add(BigInteger.valueOf(word & 1));
            significand = significand.shiftLeft(Long.SIZE).or(unsignedWord);
        }
        int shift = Math.toIntExact(-precision - actual.scaleExponent());
        assertEquals(k.shiftLeft(Math.max(shift, 0)), significand.shiftLeft(Math.max(-shift, 0)),
                () -> "Grid input " + k.toString(16));
    }

    private static byte[] gridInput(BigInteger value, int length) {
        byte[] bytes = new byte[length];
        byte[] signed = value.toByteArray();
        int copied = Math.min(length, signed.length);
        System.arraycopy(signed, signed.length - copied, bytes, length - copied, copied);
        return bytes;
    }

    private static void assertRawSamples(Function<Long2Random, ? extends Binary<?>> sample,
            Binary<?> minValue, Binary<?> infinity, Binary<?> nan, int bytes) {
        assertRawSamples(sample, rawPatterns(minValue, infinity, nan, bytes));
    }

    private static void assertRawSamples(Function<Long2Random, ? extends Binary<?>> sample, byte[][] patterns) {
        ScriptedSource source = new ScriptedSource(patterns);
        Long2Random random = new Long2Random(source);
        for (byte[] expected : patterns) {
            assertArrayEquals(expected, sample.apply(random).toBytes());
        }
        source.assertExhausted();
    }

    private static byte[][] rawPatterns(Binary<?> minValue, Binary<?> infinity, Binary<?> nan, int bytes) {
        byte[] positiveZero = new byte[bytes];
        byte[] negativeZero = positiveZero.clone();
        negativeZero[0] = (byte) 0x80;
        byte[] positiveInfinity = infinity.toBytes();
        byte[] negativeInfinity = positiveInfinity.clone();
        negativeInfinity[0] |= (byte) 0x80;
        byte[] signalingNaN = positiveInfinity.clone();
        signalingNaN[bytes - 1] = 0x21;
        byte[] quietNaN = nan.toBytes();
        quietNaN[0] |= (byte) 0x80;
        quietNaN[bytes - 1] = 0x5a;
        byte[] allOnes = new byte[bytes];
        Arrays.fill(allOnes, (byte) -1);
        byte[] asymmetric = new byte[bytes];
        for (int i = 0; i < bytes; i++) {
            asymmetric[i] = (byte) (37 * i + 11);
        }
        return new byte[][] {positiveZero, negativeZero, minValue.toBytes(), positiveInfinity, negativeInfinity,
                signalingNaN, quietNaN, allOnes, asymmetric};
    }

    private static final class ScriptedSource implements RandomGenerator {
        private final byte[][] samples;
        private int index;

        private ScriptedSource(byte[]... samples) {
            this.samples = samples;
        }

        @Override
        public void nextBytes(byte[] bytes) {
            if (index >= samples.length) {
                throw new AssertionError("Unexpected nextBytes call");
            }
            byte[] sample = samples[index++];
            assertEquals(sample.length, bytes.length, "Requested byte count");
            System.arraycopy(sample, 0, bytes, 0, bytes.length);
        }

        @Override
        public long nextLong() {
            throw new AssertionError("Expected nextBytes");
        }

        private void assertExhausted() {
            assertEquals(samples.length, index, "Consumed byte samples");
        }
    }
}
