package love.crysh.long2.util.operations;

import java.util.Objects;
import java.util.random.RandomGenerator;

import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;
import love.crysh.long2.binaries.binary256.Binary256;
import love.crysh.long2.binaries.binary640.Binary640;

/**
 * Samples wide binary floating-point values using a caller-supplied random source.
 *
 * <p>Numeric methods sample the equally spaced grid {@code K * 2^(-p)} in {@code [0, 1)},
 * where {@code p} is the target format's significand precision and {@code K} is drawn
 * from {@code [0, 2^p)}. The values are exact; zero is positive and all other results
 * are normal. This is not uniform sampling over all representable values.
 *
 * <p>Raw methods sample bit patterns instead and may return any encoding, including signed
 * zeros, subnormals, infinities and NaNs with their original payloads and signaling bits.
 * Each method that returns a mutable value produces a fresh instance.
 *
 * <p>Uniformity over the grid or the raw encodings assumes independent uniform source bits.
 * The sampling width does not imply that the source provides that much independent entropy.
 * This class makes no cryptographic security guarantee.
 *
 * <p>The source is used directly, so instances sharing a source also share its random stream.
 * Callers should use this class serially or give each thread its own source. The sequence is
 * not guaranteed to be bit-for-bit identical across library or JDK versions.
 */
public final class Long2Random {
    private static final Layout BINARY256 = new Layout(32, Binary256.FORMAT.precision(), 262143);
    private static final Layout BINARY640 = new Layout(80, Binary640.FORMAT.precision(), 8388607);
    private static final Layout BINARY1280 = new Layout(160, Binary1280.FORMAT.precision(), 134217727);

    private final RandomGenerator source;

    /**
     * Creates a sampler without drawing from or resetting the source.
     *
     * @param source the random source used by all sampling methods
     * @throws NullPointerException if {@code source} is null
     */
    public Long2Random(RandomGenerator source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /** @return a sample from the 237-bit numeric grid in {@code [0, 1)} */
    public Binary256 nextBinary256() {
        return Binary256.of(nextGridBytes(BINARY256));
    }

    /** @return a sample from the 616-bit numeric grid in {@code [0, 1)} */
    public Binary640 nextBinary640() {
        return Binary640.of(nextGridBytes(BINARY640));
    }

    /** @return a sample from the 1252-bit numeric grid in {@code [0, 1)} */
    public Binary1280 nextBinary1280() {
        return Binary1280.of(nextGridBytes(BINARY1280));
    }

    /** @return a fresh mutable sample from the 1252-bit numeric grid in {@code [0, 1)} */
    public MutableBinary1280 nextMutableBinary1280() {
        return MutableBinary1280.of(nextGridBytes(BINARY1280));
    }

    /** @return a value whose 256 encoding bits come directly from the source */
    public Binary256 nextRawBinary256() {
        return Binary256.of(nextBytes(BINARY256.bytes()));
    }

    /** @return a value whose 640 encoding bits come directly from the source */
    public Binary640 nextRawBinary640() {
        return Binary640.of(nextBytes(BINARY640.bytes()));
    }

    /** @return a value whose 1280 encoding bits come directly from the source */
    public Binary1280 nextRawBinary1280() {
        return Binary1280.of(nextBytes(BINARY1280.bytes()));
    }

    /** @return a fresh mutable value whose 1280 encoding bits come directly from the source */
    public MutableBinary1280 nextRawMutableBinary1280() {
        return MutableBinary1280.of(nextBytes(BINARY1280.bytes()));
    }

    private byte[] nextGridBytes(Layout layout) {
        byte[] bytes = nextBytes(layout.bytes());
        int precision = layout.precision();
        int fractionPrefixBits = Integer.SIZE - (bytes.length * Byte.SIZE - precision + 1);
        writePrefix(bytes, readPrefix(bytes) & ((1 << (fractionPrefixBits + 1)) - 1));

        for (int i = 0; i < bytes.length; i++) {
            int first = Byte.toUnsignedInt(bytes[i]);
            if (first != 0) {
                int length = (bytes.length - 1 - i) * Byte.SIZE
                        + Integer.SIZE - Integer.numberOfLeadingZeros(first);
                shiftLeft(bytes, precision - length);

                // Replace the normalized hidden bit along with the rest of the exponent prefix.
                int fraction = readPrefix(bytes) & ((1 << fractionPrefixBits) - 1);
                int biasedExponent = layout.bias() + length - 1 - precision;
                writePrefix(bytes, (biasedExponent << fractionPrefixBits) | fraction);
                break;
            }
        }
        return bytes;
    }

    private static void shiftLeft(byte[] bytes, int shift) {
        int whole = shift / Byte.SIZE;
        int part = shift % Byte.SIZE;
        if (part == 0) {
            if (whole != 0) {
                System.arraycopy(bytes, whole, bytes, 0, bytes.length - whole);
            }
        } else {
            // In big-endian order the remaining source bytes are at or to the right of the write.
            for (int src = whole; src < bytes.length; src++) {
                int value = Byte.toUnsignedInt(bytes[src]) << part;
                if (src + 1 < bytes.length) {
                    value |= Byte.toUnsignedInt(bytes[src + 1]) >>> (Byte.SIZE - part);
                }
                bytes[src - whole] = (byte) value;
            }
        }
        for (int i = bytes.length - whole; i < bytes.length; i++) {
            bytes[i] = 0;
        }
    }

    private static int readPrefix(byte[] bytes) {
        return (Byte.toUnsignedInt(bytes[0]) << 24) | (Byte.toUnsignedInt(bytes[1]) << 16)
                | (Byte.toUnsignedInt(bytes[2]) << 8) | Byte.toUnsignedInt(bytes[3]);
    }

    private static void writePrefix(byte[] bytes, int prefix) {
        bytes[0] = (byte) (prefix >>> 24);
        bytes[1] = (byte) (prefix >>> 16);
        bytes[2] = (byte) (prefix >>> 8);
        bytes[3] = (byte) prefix;
    }

    private byte[] nextBytes(int length) {
        byte[] bytes = new byte[length];
        source.nextBytes(bytes);
        return bytes;
    }

    private record Layout(int bytes, int precision, int bias) {}
}
