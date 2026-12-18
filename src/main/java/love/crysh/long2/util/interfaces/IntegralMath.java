package love.crysh.long2.util.interfaces;

import love.crysh.long2.util.annotations.RequiredStaticMethod;

/**
 * 定宽有符号整数的扩展数学契约。
 * 标记的静态方法由注解处理器检查，签名中的 IntegralMath 替换为具体实现类型。
 * 静态方法体是声明占位，调用者应使用具体类型的静态方法。
 * 模运算不保证常数时间。
 *
 * @param <T> 模运算的整数参数及结果类型
 */
public interface IntegralMath<T extends Integral<T>> {

    /**
     * 返回与当前整数模 {@code modulus} 同余的唯一整数，结果在 {@code [0, modulus)} 内。
     * 接收者可以为负；模数为一时返回零。
     *
     * @throws NullPointerException 模数为 null
     * @throws ArithmeticException 模数不为正
     */
    T mod(T modulus);

    /**
     * 对当前整数与 {@code other} 的完整数学乘积取模，结果在 {@code [0, modulus)} 内。
     * 因子可以为负且不必预先约减；乘积不按位宽回绕。模数为一时返回零。
     *
     * @throws NullPointerException 任一参数为 null，优先于模数符号检查
     * @throws ArithmeticException 参数均非空且模数不为正
     */
    T multiplyMod(T other, T modulus);

    /**
     * 返回绝对值，非负数返回原实例，负数按当前位宽取负。
     * 最小值取负后回绕，仍返回最小值。
     *
     * @throws NullPointerException 参数为 null
     */
    @RequiredStaticMethod
    public static IntegralMath<?> abs(IntegralMath<?> value) {
        return null;
    }

    /**
     * 按有符号数值比较并返回较大的参数，数值相等时返回 a。
     *
     * @throws NullPointerException 任一参数为 null
     */
    @RequiredStaticMethod
    public static IntegralMath<?> max(IntegralMath<?> a, IntegralMath<?> b) {
        return null;
    }

    /**
     * 按有符号数值比较并返回较小的参数，数值相等时返回 a。
     *
     * @throws NullPointerException 任一参数为 null
     */
    @RequiredStaticMethod
    public static IntegralMath<?> min(IntegralMath<?> a, IntegralMath<?> b) {
        return null;
    }

    /**
     * 从任意 Binary 实现的精确源数值向负无穷取整，越界时钳制到当前位宽的对应极值。
     * NaN 和正负零转为零，正负无穷分别转为最大值和最小值。
     * 负的非零次正规数转为负一；通过有效数字分组和位权读取精确值。
     *
     * @throws NullPointerException 参数为 null
     */
    @RequiredStaticMethod
    public static IntegralMath<?> ofFloor(Binary<?> value) {
        return null;
    }

    /**
     * 将有限 double 向负无穷取整，越界时钳制到当前位宽的对应极值。
     * NaN 和正负零转为零，正负无穷分别转为最大值和最小值。
     */
    @RequiredStaticMethod
    public static IntegralMath<?> ofFloor(double value) {
        return null;
    }
}
