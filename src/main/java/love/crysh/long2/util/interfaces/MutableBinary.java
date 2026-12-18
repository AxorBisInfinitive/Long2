package love.crysh.long2.util.interfaces;

/**
 * 可变的二进制浮点数契约。
 *
 * <p>继承自 {@link Binary} 的观察方法和纯数值操作不修改接收者或参数。
 * 纯运算结果可独立修改，即使数值等同于某个输入，也不能返回任一输入或共享的可变实例。
 * 只有 {@code set*} 和 {@code *Assign} 方法原地修改接收者。
 *
 * <p>所有原地方法成功时返回接收者自身，允许链式调用。在没有并发写入的前提下，
 * 结果等同于先读取全部输入的调用前状态，再提交更新，接收者与参数别名也适用。
 * 即使特殊值可提前决定结果，也必须先校验所有引用参数。
 * 参数校验、解析或转换失败时，接收者的原始位模式保持不变。
 *
 * <p>具体实现仍直接声明格式和静态工厂。每次调用工厂得到独立可变实例，不公开共享
 * 可变数值常量。可变对象通常不是线程安全的；值变化会影响散列和排序，作为稳定键时
 * 应使用不可变快照。
 *
 * @param <T> 实现类型自身，原地运算的参数和结果使用该类型
 */
public interface MutableBinary<T extends MutableBinary<T>> extends Binary<T> {

    /**
     * 返回当前值的独立可变副本。
     *
     * <p>副本保留相同的格式和完整原始位模式，不共享可写存储。
     */
    T copy();

    /**
     * 返回当前值的独立不可变快照。
     *
     * <p>快照不受接收者后续修改影响，并保留当前数值格式及数值语义，包括负零
     * 和无穷的符号；原始编码能够表达的 NaN 信息
     * 应按对应不可变类型的编码能力处理。
     */
    ImmutableBinary<?> toImmutable();

    /**
     * 将当前值设为另一个 Binary 的精确源数值，按当前格式直接舍入。
     * 保留零和无穷的符号；不保证保留 NaN 的原始编码。
     *
     * @throws NullPointerException {@code value} 为 {@code null}
     */
    T set(Binary<?> value);

    /**
     * 将当前值设为整数的精确源数值，按当前格式直接舍入。
     *
     * @throws NullPointerException {@code value} 为 {@code null}
     */
    T set(Integral<?> value);

    /** 将当前值设为有符号 long 的精确数值。 */
    T set(long value);

    /** 将当前值设为 float 的精确源数值，按当前格式直接舍入。 */
    T set(float value);

    /** 将当前值设为 double 的精确源数值，按当前格式直接舍入。 */
    T set(double value);

    /**
     * 解析十进制文本并写入当前值，语法和舍入规则与具体实现的
     * {@code of(String)} 工厂相同。
     *
     * @throws NullPointerException {@code value} 为 {@code null}
     * @throws NumberFormatException {@code value} 不符合具体格式接受的语法
     */
    T setText(String value);

    /**
     * 按当前实现的原始大端序编码恢复当前值。
     *
     * <p>该方法不执行数值转换，不补零、不截断，并应完整保留当前编码格式
     * 能表达的原始位模式，包括负零以及 NaN 的编码信息。不修改或持有输入数组。
     *
     * @throws NullPointerException bytes 为 null
     * @throws IllegalArgumentException bytes 长度不符合当前实现的编码要求
     */
    T setRawBytes(byte[] bytes);

    /** 将 {@code this + other} 的结果写回当前对象。 */
    T addAssign(T other);

    /** 将同格式 Binary 值与当前值相加并写回当前对象。 */
    T addAssign(Binary<?> other);

    /** 将 {@code this - other} 的结果写回当前对象。 */
    T subtractAssign(T other);

    /** 从当前值减去同格式 Binary 值并写回当前对象。 */
    T subtractAssign(Binary<?> other);

    /** 将 {@code this * other} 的结果写回当前对象。 */
    T multiplyAssign(T other);

    /** 将当前值乘以同格式 Binary 值并写回当前对象。 */
    T multiplyAssign(Binary<?> other);

    /** 将 {@code this / other} 的结果写回当前对象。 */
    T divideAssign(T other);

    /** 将当前值除以同格式 Binary 值并写回当前对象。 */
    T divideAssign(Binary<?> other);

    /** 将 Java 浮点余数 {@code this - n * other} 的结果写回当前对象。 */
    T remainderAssign(T other);

    /** 将当前值对同格式 Binary 值的 Java 浮点余数写回当前对象。 */
    T remainderAssign(Binary<?> other);

    /** 将 IEEE 754 最近整数商余数的结果写回当前对象。 */
    T ieeeRemainderAssign(T other);

    /** 将当前值对同格式 Binary 值的 IEEE 754 余数写回当前对象。 */
    T ieeeRemainderAssign(Binary<?> other);

    /**
     * 精确计算 {@code this * multiplier + addend}，只舍入一次后写回当前对象。
     */
    T fmaAssign(T multiplier, T addend);

    /**
     * 精确计算 {@code this * multiplier + addend}，只舍入一次后写回当前对象。
     * 接收者和两个操作数必须具有相同格式。
     */
    T fmaAssign(Binary<?> multiplier, Binary<?> addend);

    /** 将当前值取负后写回；NaN 的处理遵循 {@link Binary#negate()}。 */
    T negateAssign();

    /** 将当前值取绝对值后写回；NaN 的处理遵循 {@link BinaryMath#abs(Binary)}。 */
    T absAssign();

    /** 将当前值的正确舍入平方根写回。 */
    T sqrtAssign();

    /** 将当前值乘以 {@code 2^scaleFactor} 并正确舍入后写回。 */
    T scalbAssign(long scaleFactor);

    /** 将当前值替换为朝正无穷方向的相邻值。 */
    T nextUpAssign();

    /** 将当前值替换为朝负无穷方向的相邻值。 */
    T nextDownAssign();
}
