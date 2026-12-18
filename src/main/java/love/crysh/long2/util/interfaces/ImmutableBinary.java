package love.crysh.long2.util.interfaces;

import love.crysh.long2.util.annotations.RequiredStaticField;

/**
 * 不可变的二进制浮点数契约。
 *
 * <p>实例的数值和原始编码在构造后不变。继承的纯运算返回同一具体实现类型，
 * 因而结果同样不可变。此接口不添加可变操作。
 *
 * <p>九个数值常量是实现类必须直接声明的 AP 契约；接口字段仅为契约占位，
 * 调用者应使用具体实现类的对应常量。
 *
 * @param <T> 不可变实现类型自身
 */
public interface ImmutableBinary<T extends ImmutableBinary<T>> extends Binary<T> {

    /** 正零，符号位为零。 */
    @RequiredStaticField
    ImmutableBinary<?> ZERO = null;

    /** 负零，符号位为一。 */
    @RequiredStaticField
    ImmutableBinary<?> NEGATIVE_ZERO = null;

    /** 精确表示数值一的常量。 */
    @RequiredStaticField
    ImmutableBinary<?> ONE = null;

    /** 最小非零正数，数值为 {@code 2^(emin-p+1)}，不表示最负有限数。 */
    @RequiredStaticField
    ImmutableBinary<?> MIN_VALUE = null;

    /** 最小正常正数，数值为 {@code 2^emin}。 */
    @RequiredStaticField
    ImmutableBinary<?> MIN_NORMAL = null;

    /** 最大有限正数，数值为 {@code (2-2^(1-p)) * 2^emax}，取负后为最负有限数。 */
    @RequiredStaticField
    ImmutableBinary<?> MAX_VALUE = null;

    /** 正无穷，符号位为零。 */
    @RequiredStaticField
    ImmutableBinary<?> POSITIVE_INFINITY = null;

    /** 负无穷，符号位为一。 */
    @RequiredStaticField
    ImmutableBinary<?> NEGATIVE_INFINITY = null;

    /** 正的 quiet NaN 常量，不规定 payload。 */
    @RequiredStaticField
    ImmutableBinary<?> NaN = null;
}
