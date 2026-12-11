package love.crysh.long2.util.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Requires each concrete implementation of the declaring interface to
 * directly declare a matching public static field.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.CLASS)
public @interface RequiredStaticField {
    /**
     * An implementation assignable to this interface is exempt from declaring
     * the field. The default exempts no implementation.
     *
     * @return the interface that identifies exempt implementations
     */
    Class<?> unlessImplementationAssignableTo() default void.class;
}
