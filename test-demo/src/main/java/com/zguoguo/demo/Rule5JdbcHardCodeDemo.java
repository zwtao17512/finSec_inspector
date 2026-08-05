package com.zguoguo.demo;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * 规则5测试：JDBC 硬编码账号密码检测
 *
 * 预期效果（安装插件后打开此文件）：
 * - badGetConnection 方法触发告警（DriverManager.getConnection 硬编码账号密码）
 * - goodGetConnection 方法不会告警（使用变量，非字面量）
 * - goodGetConnectionByVar 方法不会告警（参数为变量引用）
 */
public class Rule5JdbcHardCodeDemo {

    /**
     * 【触发告警】硬编码数据库账号密码
     * 第2、3参数为字符串字面量 → 命中检测
     */
    public Connection badGetConnection() throws Exception {
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/trade_db",
                "root",
                "123456"
        );
    }

    /**
     * 【触发告警】另一种硬编码写法（Oracle）
     */
    public Connection badGetConnectionOracle() throws Exception {
        return DriverManager.getConnection("jdbc:oracle:thin:@localhost:1521:orcl", "admin", "Admin@123");
    }

    /**
     * 【合规通过】使用变量引用，非字面量
     */
    public Connection goodGetConnection(String url, String user, String password) throws Exception {
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * 【合规通过】从配置读取（示意）
     */
    public Connection goodGetConnectionByVar() throws Exception {
        String url = System.getProperty("db.url");
        String user = System.getProperty("db.user");
        String pwd = System.getProperty("db.password");
        return DriverManager.getConnection(url, user, pwd);
    }
}
