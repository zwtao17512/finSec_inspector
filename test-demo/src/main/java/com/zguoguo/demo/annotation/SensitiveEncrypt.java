package com.zguoguo.demo.annotation;

import java.lang.annotation.*;

/**
 * 敏感字段脱敏注解（自定义）
 * 标注后表示字段已做加密/脱敏处理
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SensitiveEncrypt {
    SensitiveType type() default SensitiveType.ID_CARD;
}
