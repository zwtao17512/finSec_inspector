package com.zguoguo.demo;

/**
 * 规则4测试：日志敏感明文检测
 *
 * 预期效果（安装插件后打开此文件）：
 * - badLogIdCard 方法触发告警（log.info 打印身份证明文）
 * - badLogBankCard 方法触发告警（log.error 打印银行卡明文）
 * - goodLogMasked 方法不会告警（已脱敏）
 * - normalLog 方法不会告警（不含敏感明文）
 */
public class Rule4LogSensitiveDemo {

    /**
     * 【触发告警】日志打印身份证明文
     */
    public void badLogIdCard(String userId) {
        // 身份证号 18 位，匹配 \d{17}[0-9Xx]
        log.info("用户身份证号=110101199001011234");
    }

    /**
     * 【触发告警】日志打印银行卡明文
     */
    public void badLogBankCard(String userId) {
        // 银行卡号 19 位，匹配 \d{16,19}
        log.error("银行卡号=6222020200011111111");
    }

    /**
     * 【触发告警】日志拼接打印敏感明文
     */
    public void badLogConcat(String name) {
        log.info("用户" + name + "的身份证=32010219900307123X");
    }

    /**
     * 【合规通过】已脱敏处理
     */
    public void goodLogMasked(String idCard) {
        String masked = maskIdCard(idCard);
        log.info("用户身份证号=" + masked);
    }

    /**
     * 普通日志，不含敏感信息
     */
    public void normalLog(String message) {
        log.info("系统消息=" + message);
    }

    // ---- mock log ----
    private static class log {
        static void info(String msg) { System.out.println(msg); }
        static void error(String msg) { System.err.println(msg); }
    }

    private String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() < 11) return "***";
        return idCard.substring(0, 6) + "********" + idCard.substring(14);
    }
}
