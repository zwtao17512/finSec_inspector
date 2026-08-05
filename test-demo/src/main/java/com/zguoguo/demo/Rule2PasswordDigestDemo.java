package com.zguoguo.demo;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 规则2测试：密码哈希安全检测
 *
 * 预期效果（安装插件后打开此文件）：
 * - badHashPassword 方法会触发【高危】红色错误告警（使用了 MD5）
 * - badHashPwd 方法会触发【高危】红色错误告警（使用了 SHA-1）
 * - goodHashPassword 方法不会告警（使用了 SM3）
 * - goodHashPasswordBCrypt 方法不会告警（使用了 BCrypt）
 * - normalMethod 方法不会告警（不涉及密码）
 */
public class Rule2PasswordDigestDemo {

    /**
     * 【触发告警】使用 MD5 处理密码 —— 禁止
     */
    public String badHashPassword(String password) throws NoSuchAlgorithmException {
        MessageDigest md5 = MessageDigest.getInstance("MD5");
        byte[] digest = md5.digest(password.getBytes());
        return bytesToHex(digest);
    }

    /**
     * 【触发告警】使用 SHA-1 处理密码 —— 禁止
     */
    public String badHashPwd(String password) throws NoSuchAlgorithmException {
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        byte[] digest = sha1.digest(password.getBytes());
        return bytesToHex(digest);
    }

    /**
     * 【合规通过】使用 SM3 国密算法
     */
    public String goodHashPassword(String password) throws NoSuchAlgorithmException {
        MessageDigest sm3 = MessageDigest.getInstance("SM3");
        byte[] digest = sm3.digest(password.getBytes());
        return bytesToHex(digest);
    }

    /**
     * 【合规通过】使用 BCrypt 加盐（示意写法）
     */
    public String goodHashPasswordBCrypt(String password) {
        // BCrypt 加盐哈希，安全合规
        return bcryptHash(password, "randomSalt");
    }

    /**
     * 普通方法，不涉及 password 关键字，不会触发检测
     */
    public String normalMethod(String input) {
        return input.toUpperCase();
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private String bcryptHash(String password, String salt) {
        return password + salt; // 示意
    }
}
