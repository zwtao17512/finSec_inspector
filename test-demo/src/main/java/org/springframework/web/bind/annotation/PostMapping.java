package org.springframework.web.bind.annotation;

import java.lang.annotation.*;

/**
 * Mock Spring @PostMapping 注解（仅用于测试）
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface PostMapping {
    String value() default "";
}
