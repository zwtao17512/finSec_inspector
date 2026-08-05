package com.zguoguo.demo;

import org.springframework.web.bind.annotation.PostMapping;

/**
 * 规则3补充测试：纯 @PostMapping 触发（类名不含 Trade）
 *
 * 预期效果：
 * - badPost 方法触发告警（有 @PostMapping，缺 @SecureTransfer）
 * - goodPost 方法不触发（有 @SecureTransfer）
 */
public class Rule3bPostApiDemo {

    @PostMapping("/api/payment/pay")
    public String badPost(String data) {
        return data;
    }

    @com.zguoguo.demo.annotation.SecureTransfer(ssl = true)
    @PostMapping("/api/payment/secure")
    public String goodPost(String data) {
        return data;
    }
}
