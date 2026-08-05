package com.zguoguo.demo;

import javax.persistence.Entity;
import org.springframework.web.bind.annotation.PostMapping;
import com.zguoguo.demo.annotation.SecureTransfer;
import com.zguoguo.demo.annotation.SensitiveEncrypt;
import com.zguoguo.demo.annotation.SensitiveType;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;

/**
 * 综合测试：在一个文件中触发全部 5 条规则
 *
 * 打开此文件后，应能看到以下告警：
 * 1. badIdCard 字段 — 黄色波浪线（规则1：敏感字段未脱敏）
 * 2. badHashPassword 方法 — 红色错误（规则2：MD5 处理密码）
 * 3. badTradeApi 方法 — 黄色波浪线（规则3：缺少 @SecureTransfer）
 * 4. badLog 方法 — 黄色波浪线（规则4：日志打印敏感明文）
 * 5. badJdbc 方法 — 红色错误（规则5：硬编码数据库密码）
 */
@Entity
public class AllRulesDemo {

    // ===== 规则1：敏感字段未脱敏 =====
    @SensitiveEncrypt(type = SensitiveType.ID_CARD)
    private String badIdCard;
    @SensitiveEncrypt(type = SensitiveType.BANK_CARD)
    private String badBankCard;

    @SensitiveEncrypt(type = SensitiveType.ID_CARD)
    private String goodIdCard;

    // ===== 规则2：MD5 处理密码 =====
    public String badHashPassword(String password) throws NoSuchAlgorithmException {
        MessageDigest md5 = MessageDigest.getInstance("MD5");
        return bytesToHex(md5.digest(password.getBytes()));
    }

    // ===== 规则3：交易接口缺少 @SecureTransfer =====
    @PostMapping("/api/trade/create")
    public String badTradeApi(String data) {
        return data;
    }

    @SecureTransfer(ssl = true, encryptAlgorithm = "SM4")
    @PostMapping("/api/trade/secure")
    public String goodTradeApi(String data) {
        return data;
    }

    // ===== 规则4：日志打印敏感明文 =====
    public void badLog() {
        log.info("身份证=110101199001011234");
    }

    // ===== 规则5：JDBC 硬编码 =====
    public Connection badJdbc() throws Exception {
        return DriverManager.getConnection("jdbc:mysql://localhost:3306/db", System.getProperty("db.user", ""), System.getProperty("db.password", ""));
    }

    // ===== 工具方法 =====
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static class log {
        static void info(String msg) { System.out.println(msg); }
    }
}
