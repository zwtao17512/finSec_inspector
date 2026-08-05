package javax.persistence;

import java.lang.annotation.*;

/**
 * Mock JPA @Entity 注解（仅用于测试，模拟 javax.persistence.Entity）
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Entity {
    String name() default "";
}
