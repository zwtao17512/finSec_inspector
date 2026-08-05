package com.zguoguo.demo.annotation;

import java.lang.annotation.*;

/**
 * 传输安全注解（自定义）
 * 标注后表示接口已启用 SSL + 加密传输
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SecureTransfer {
    boolean ssl() default false;
    String encryptAlgorithm() default "";
}
