package com.zguoguo.demo;

import org.springframework.web.bind.annotation.PostMapping;
import com.zguoguo.demo.annotation.SecureTransfer;

/**
 * 规则3测试：交易接口传输安全检测
 *
 * 预期效果（安装插件后打开此文件）：
 * - badCreateTrade 方法会触发【合规告警】（有 @PostMapping 但缺少 @SecureTransfer）
 * - badRefund 方法会触发【合规告警】（类名含 Trade，缺少 @SecureTransfer）
 * - goodCreateTrade 方法不会告警（已有 @SecureTransfer）
 * - normalMethod 方法不会告警（非 POST、类名不含 Trade）
 */
public class Rule3TradeApiDemo {

    /**
     * 【触发告警】POST 接口缺少传输安全注解
     */
    @PostMapping("/api/trade/create")
    public String badCreateTrade(String tradeData) {
        return "trade created: " + tradeData;
    }

    /**
     * 【触发告警】虽然不是 POST，但类名含 Trade，仍需 @SecureTransfer
     */
    public String badRefund(String orderId) {
        return "refund processed: " + orderId;
    }

    /**
     * 【合规通过】已有 @SecureTransfer 注解
     */
    @SecureTransfer(ssl = true, encryptAlgorithm = "SM4")
    @PostMapping("/api/trade/transfer")
    public String goodCreateTrade(String tradeData) {
        return "secure trade: " + tradeData;
    }

    /**
     * 普通方法，不会告警（非 POST + 类名虽含 Trade 但... 实际上类名含 Trade 会触发）
     * 注意：因为类名是 Rule3TradeApiDemo，包含 "Trade"，所以此类中所有方法都会被检测
     * 此方法加 @SecureTransfer 后即合规
     */
    @SecureTransfer(ssl = true)
    public String goodQuery(String orderId) {
        return "query: " + orderId;
    }
}
