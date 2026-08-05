# FinSec Inspector 测试用例

## 使用方法

1. 用 IntelliJ IDEA 打开 `test-demo` 目录（作为独立项目）
2. 确保已安装 FinSec Inspector 插件
3. 打开以下任意测试文件，即可看到告警效果

## 测试文件说明

| 文件 | 规则 | 告警级别 | 说明 |
|------|------|----------|------|
| `Rule1SensitiveFieldDemo.java` | 规则1 敏感字段脱敏 | 黄色 WEAK WARNING | JPA实体类的身份证/银行卡字段未加 @SensitiveEncrypt |
| `Rule2PasswordDigestDemo.java` | 规则2 密码哈希安全 | 红色 ERROR | 使用 MD5/SHA-1 处理密码 |
| `Rule3TradeApiDemo.java` | 规则3 交易接口传输安全 | 黄色 WEAK WARNING | @PostMapping 接口或类名含 Trade，缺少 @SecureTransfer |
| `Rule3bPostApiDemo.java` | 规则3 补充 | 黄色 WEAK WARNING | 纯 @PostMapping 触发（类名不含 Trade） |
| `Rule4LogSensitiveDemo.java` | 规则4 日志敏感明文 | 黄色 WEAK WARNING | log.info/error 打印身份证/银行卡明文 |
| `Rule5JdbcHardCodeDemo.java` | 规则5 JDBC硬编码 | 红色 ERROR | DriverManager.getConnection 硬编码账号密码 |
| `AllRulesDemo.java` | 五合一 | 混合 | 一个文件触发全部 5 条规则 |

## 每个文件的预期效果

每个测试文件中，方法/字段命名用 `bad*` 表示会触发告警，`good*` 表示合规通过，`normal*` 表示不相关。

## Quick Fix 测试

将光标放在告警位置，按 `Alt+Enter`：
- 规则1：显示「[付费解锁]自动添加@SensitiveEncrypt脱敏注解」，点击后自动添加注解
- 规则2：显示「[付费解锁]替换为SM3加盐加密代码」
- 规则3：显示「[付费解锁]添加接口传输安全注解」，点击后自动添加 @SecureTransfer
- 规则4：显示「[付费解锁]替换为脱敏工具输出日志」
- 规则5：显示「[付费解锁]替换为@Value读取配置」

## Mock 依赖说明

测试项目自带以下 mock 类，无需引入外部依赖：
- `javax.persistence.Entity` — 模拟 JPA 注解
- `org.springframework.web.bind.annotation.PostMapping` — 模拟 Spring 注解
- `com.zguoguo.demo.annotation.SecureTransfer` — 传输安全注解
- `com.zguoguo.demo.annotation.SensitiveEncrypt` — 脱敏注解
- `com.zguoguo.demo.annotation.SensitiveType` — 敏感类型枚举
