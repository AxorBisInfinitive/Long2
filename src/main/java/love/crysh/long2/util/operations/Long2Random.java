package love.crysh.long2.util.operations;

import java.util.Objects;
import java.util.random.RandomGenerator;

import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;
import love.crysh.long2.binaries.binary256.Binary256;
import love.crysh.long2.binaries.binary640.Binary640;

/**
 * 使用调用方提供的随机源采样宽位二进制浮点数。
 *
 * <p>数值采样方法在 {@code [0, 1)} 内的等间距网格 {@code K * 2^(-p)} 上采样，
 * 其中 {@code p} 为目标格式的有效数字精度，整数 {@code K} 从 {@code [0, 2^p)} 中抽取。
 * 所得数值均可精确表示，零为正零，其余结果均为正常数。
 * 这不是在目标格式的所有可表示数值上均匀采样。
 *
 * <p>原始编码采样方法直接采样位模式，可以返回任意编码，包括带符号的零、次正规数、
 * 无穷和 NaN，并保留 NaN 的原始载荷和信号位。返回可变值的方法每次都创建新实例。
 *
 * <p>网格或原始编码上的均匀性以随机源提供独立且均匀的位为前提。
 * 采样位宽并不意味着随机源提供了同等数量的独立熵。本类不保证密码学安全性。
 *
 * <p>本类直接使用随机源，共用同一随机源的实例也共用同一随机序列。
 * 调用方应串行使用本类，或为每个线程提供独立的随机源。
 * 不保证不同库版本或 JDK 版本生成的序列逐位一致。
 */
public final class Long2Random {
    private static final Layout BINARY256 = new Layout(32, Binary256.FORMAT.precision(), 262143);
    private static final Layout BINARY640 = new Layout(80, Binary640.FORMAT.precision(), 8388607);
    private static final Layout BINARY1280 = new Layout(160, Binary1280.FORMAT.precision(), 134217727);

    private final RandomGenerator source;

    /**
     * 创建采样器，不读取或重置随机源。
     *
     * @param source 所有采样方法使用的随机源
     * @throws NullPointerException {@code source} 为 {@code null}
     */
    public Long2Random(RandomGenerator source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /** @return 从 {@code [0, 1)} 内的 237 位精度网格抽取的样本 */
    public Binary256 nextBinary256() {
        return Binary256.of(nextGridBytes(BINARY256));
    }

    /** @return 从 {@code [0, 1)} 内的 616 位精度网格抽取的样本 */
    public Binary640 nextBinary640() {
        return Binary640.of(nextGridBytes(BINARY640));
    }

    /** @return 从 {@code [0, 1)} 内的 1252 位精度网格抽取的样本 */
    public Binary1280 nextBinary1280() {
        return Binary1280.of(nextGridBytes(BINARY1280));
    }

    /** @return 从 {@code [0, 1)} 内的 1252 位精度网格抽取的样本，以新建的可变实例返回 */
    public MutableBinary1280 nextMutableBinary1280() {
        return MutableBinary1280.of(nextGridBytes(BINARY1280));
    }

    /** @return 全部 256 个编码位均直接来自随机源的值 */
    public Binary256 nextRawBinary256() {
        return Binary256.of(nextBytes(BINARY256.bytes()));
    }

    /** @return 全部 640 个编码位均直接来自随机源的值 */
    public Binary640 nextRawBinary640() {
        return Binary640.of(nextBytes(BINARY640.bytes()));
    }

    /** @return 全部 1280 个编码位均直接来自随机源的值 */
    public Binary1280 nextRawBinary1280() {
        return Binary1280.of(nextBytes(BINARY1280.bytes()));
    }

    /** @return 新建的可变值，全部 1280 个编码位均直接来自随机源 */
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

                // 将归一化后露出的隐含位连同其余指数前缀一并替换。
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
            // 按大端序处理时，尚未读取的源字节位于当前写入位置或其右侧。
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
