package love.crysh.long2.util.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 在必需静态方法的契约中保留带有此注解的参数的完整类型树，
 * 不将其中的契约接口替换为实现类型。
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.CLASS)
public @interface PreserveContractType {
}
