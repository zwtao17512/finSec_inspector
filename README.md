<div align="center">

<img src="src/main/resources/META-INF/pluginIcon.svg" width="120" height="120" alt="FinSec Inspector Logo"/>

# FinSec Inspector

### 金融等保代码安全检查 · IntelliJ IDEA 插件

**编码阶段实时检测 Java 金融数据安全合规风险，依据等保三级与 JR/T 0092 规范，Alt+Enter 一键修复**

[![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)](https://github.com/zwtao17512/finSec_inspector)
[![IDEA](https://img.shields.io/badge/IntelliJ%20IDEA-2025.2-orange.svg)](https://www.jetbrains.com/idea/)
[![Java](https://img.shields.io/badge/Java-17%2B-red.svg)](https://openjdk.org/)
[![License](https://img.shields.io/badge/license-Apache--2.0-green.svg)](#-license)
[![Platform](https://img.shields.io/badge/platform-Community%20%7C%20Ultimate-purple.svg)](#%EF%B8%8F-安装)

</div>

---

## 📖 项目简介

**FinSec Inspector** 是一款面向金融行业的 IntelliJ IDEA 静态代码安全检查插件。

它依据 **《网络安全等级保护基本要求》等保三级** 及 **JR/T 0092 金融数据安全规范**，在你编写代码的瞬间实时检测金融业务中常见的数据安全合规风险，并通过 `Alt + Enter` 提供一键修复方案——**无需运行代码、无需启动扫描任务，问题在敲下回车的那一刻就被发现。**

> 💡 适用场景：金融机构核心/支付系统代码安全合规自查、等保三级测评前的代码层预检、金融科技团队 Code Review 安全规范自动化执行。

---

## ✨ 核心特性

| 特性 | 说明 |
|------|------|
| ⚡ **实时检测** | 基于 IntelliJ Platform PSI 原生 API，编码阶段即时高亮告警，零延迟、零等待 |
| 🔧 **一键修复** | 全部 5 条规则均支持 `Alt + Enter` 快速修复，自动生成合规代码 |
| 🚦 **分级告警** | 高危问题（密码弱哈希、JDBC 硬编码）标记为 `ERROR`，一般问题标记为 `WARNING` |
| ⚙️ **规则可配置** | 在 `Settings → Editor → Inspections → FinSec Inspector` 中可单独开关每条规则 |
| 🪶 **轻量零依赖** | 纯 IntelliJ Platform 原生实现，不引入任何第三方运行时依赖，启动无负担 |
| 🇨🇳 **国密优先** | 修复方案默认采用 SM3 / SM4 国密算法，符合金融行业密码应用要求 |

---

## 🛡️ 检测规则（共 5 条）

| # | 规则名称 | 检测内容 | 级别 | 监管依据 |
|---|----------|----------|:----:|----------|
| 1 | **敏感字段合规检测** | JPA 实体类中身份证号、银行卡号、手机号等敏感字段必须标注 `@SensitiveEncrypt` 脱敏注解 | 🟡 WARNING | 等保三级 · JR/T 0092 |
| 2 | **密码哈希安全检测** | 禁止使用 MD5 / SHA-1 等弱哈希算法处理用户密码，必须使用 SM3 或 BCrypt 加盐 | 🔴 ERROR | 等保三级 · GM/T 0008 |
| 3 | **交易接口传输安全检测** | 资金/交易类 POST 接口必须标注 `@SecureTransfer(ssl=true)` 传输安全注解 | 🟡 WARNING | 网络安全法 · 数据传输加密要求 |
| 4 | **日志敏感明文检测** | 日志输出中禁止直接打印身份证号、银行卡号等敏感明文数据 | 🟡 WARNING | 等保三级 · 日志安全审计 |
| 5 | **JDBC 硬编码检测** | 禁止在代码中硬编码数据库连接账号密码，应迁移至配置文件 | 🔴 ERROR | 等保三级 · 数据安全法 |

---

## 🎬 效果演示

### 规则 1 · 敏感字段脱敏

```java
@Entity
public class UserInfo {

    // ❌ 告警：身份证字段缺少 @SensitiveEncrypt 脱敏注解
    private String idCard;

    // ✅ 合规：已标注脱敏注解
    @SensitiveEncrypt(type = SensitiveType.ID_CARD)
    private String goodIdCard;
}
```

**Alt + Enter 修复** → 自动推断敏感类型并添加 `@SensitiveEncrypt(type = SensitiveType.ID_CARD)`

---

### 规则 2 · 密码哈希安全

```java
// ❌ 告警：禁止使用 MD5 处理用户密码
MessageDigest md5 = MessageDigest.getInstance("MD5");

// ✅ 合规：使用国密 SM3 加盐哈希
MessageDigest md5 = MessageDigest.getInstance("SM3");
```

**Alt + Enter 修复** → 将弱哈希算法参数自动替换为 `SM3`

---

### 规则 3 · 交易接口传输安全

```java
// ❌ 告警：交易接口缺少传输安全注解
@PostMapping("/api/trade/create")
public String createTrade(String data) { ... }

// ✅ 合规：已标注传输安全注解
@SecureTransfer(ssl = true, encryptAlgorithm = "SM4")
@PostMapping("/api/trade/secure")
public String secureTrade(String data) { ... }
```

**Alt + Enter 修复** → 自动添加 `@SecureTransfer(ssl = true, encryptAlgorithm = "SM4")`

---

### 规则 4 · 日志敏感明文

```java
// ❌ 告警：日志中直接打印身份证明文
log.info("身份证=110101199001011234");

// ✅ 合规：使用脱敏工具输出
log.info("身份证=" + SensitiveUtils.mask("110101199001011234"));
```

---

### 规则 5 · JDBC 硬编码

```java
// ❌ 告警：硬编码数据库账号密码
DriverManager.getConnection(url, "admin", "123456");

// ✅ 合规：从配置文件读取
DriverManager.getConnection(
    url,
    System.getProperty("db.user", ""),
    System.getProperty("db.password", "")
);
```

**Alt + Enter 修复** → 将字面量替换为 `System.getProperty(...)` 配置读取

> 📸 完整效果截图请参考 [`docs/screenshots`](docs/screenshots) 目录（即将补充）

---

## 🛠️ 安装

### 方式一：JetBrains 插件市场（推荐）

> 插件审核通过后可直接搜索安装

1. 打开 IntelliJ IDEA → `Settings` / `Preferences`
2. 选择 `Plugins` → `Marketplace`
3. 搜索 **FinSec Inspector**
4. 点击 `Install`，重启 IDE 即可

### 方式二：本地安装

1. 从 [Releases](https://github.com/zwtao17512/finSec_inspector/releases) 下载最新 `finSec_inspector-1.0.0.zip`
2. IntelliJ IDEA → `Settings` → `Plugins` → ⚙️ → `Install Plugin from Disk...`
3. 选择下载的 zip 文件，重启 IDE

### 环境要求

| 项目 | 要求 |
|------|------|
| IntelliJ IDEA | **2025.2**（Community / Ultimate 均可） |
| JDK | 17 及以上 |
| 依赖插件 | Java 插件（IDEA 自带） |

---

## 📐 使用方法

安装插件后，**无需任何额外配置**，打开任意 Java 项目即可自动生效：

1. **实时检测**：在编辑器中编写或打开 Java 文件，违规代码会立即出现波浪线告警
2. **一键修复**：将光标置于告警位置，按 `Alt + Enter`（macOS: `Option + Enter`），选择对应的修复方案
3. **批量检查**：`Code → Inspect Code` 对整个项目进行批量安全扫描
4. **规则配置**：`Settings → Editor → Inspections → FinSec Inspector`，可单独开关每条规则

### 快速体验

仓库内置了完整的测试用例，位于 [`test-demo`](test-demo) 目录：

```bash
# 用 IntelliJ IDEA 打开 test-demo 目录作为独立项目
# 打开后即可在以下文件中看到告警效果：
#   Rule1SensitiveFieldDemo.java   规则1：敏感字段脱敏
#   Rule2PasswordDigestDemo.java   规则2：密码哈希安全
#   Rule3TradeApiDemo.java         规则3：交易接口传输安全
#   Rule4LogSensitiveDemo.java     规则4：日志敏感明文
#   Rule5JdbcHardCodeDemo.java     规则5：JDBC 硬编码
#   AllRulesDemo.java              五合一综合演示
```

---

## 🏗️ 项目结构

```
finSec_inspector/
├── src/main/
│   ├── java/com/zguoguo/inspector/
│   │   ├── SensitiveFieldInspection.java     # 规则1：敏感字段合规检测
│   │   ├── PasswordDigestInspection.java     # 规则2：密码哈希安全检测
│   │   ├── TradeApiSecureInspection.java     # 规则3：交易接口传输安全检测
│   │   ├── LogSensitivePlainInspection.java  # 规则4：日志敏感明文检测
│   │   ├── JdbcHardCodeInspection.java       # 规则5：JDBC 硬编码检测
│   │   └── util/
│   │       ├── PsiHelper.java                # PSI 操作工具类
│   │       └── AuthHelper.java               # 授权校验工具类
│   └── resources/META-INF/
│       ├── plugin.xml                        # 插件配置清单
│       └── pluginIcon.svg                    # 插件图标
├── test-demo/                                # 内置测试用例项目
├── build.gradle.kts                          # Gradle 构建脚本
├── gradle.properties                         # 构建配置
└── settings.gradle.kts                       # 项目设置
```

---

## 🔨 从源码构建

```bash
# 克隆仓库
git clone https://github.com/zwtao17512/finSec_inspector.git
cd finSec_inspector

# 构建插件（生成 zip 包）
./gradlew buildPlugin

# 构建产物位于 build/distributions/
```

> 构建需要 JDK 17+ 及网络访问（首次构建需下载 IntelliJ Platform SDK）。

---

## 📜 监管依据

本插件的检测规则设计参考以下法律法规与行业标准：

| 文件 | 相关要求 |
|------|----------|
| 《网络安全等级保护基本要求》等保三级 | 数据保密性、密码安全、身份鉴别信息安全管理 |
| JR/T 0092 金融数据安全规范 | 敏感数据存储加密、数据分类分级保护 |
| GM/T 0008 安全密码算法使用规范 | 密码算法选型与使用要求 |
| 《网络安全法》 | 敏感业务数据传输加密 |
| 《数据安全法》 | 数据安全保护技术要求 |
| 《网络数据安全管理条例》 | 数据传输加密要求 |

---

## 🗺️ Roadmap

- [x] 5 条核心金融等保检测规则
- [x] 全规则 Alt+Enter 一键修复
- [x] 规则独立开关配置
- [ ] 扩展支持 Spring Boot / MyBatis 等主流框架的专项检测
- [ ] 增加金融行业 API 密钥硬编码检测
- [ ] 接入团队级安全报告导出（PDF / HTML）
- [ ] 兼容更多 IntelliJ IDEA 版本范围
- [ ] 提供英文国际化支持

---

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

- 发现 Bug 或有功能建议 → [提交 Issue](https://github.com/zwtao17512/finSec_inspector/issues)
- 想要贡献代码 → Fork 仓库并提交 PR
- 问题反馈邮箱：549230214@qq.com

---

## 📄 License

本项目采用 [Apache License 2.0](LICENSE) 开源协议。

---

<div align="center">

**如果这个插件对你有帮助，欢迎 ⭐ Star 支持一下！**

Made with 🛡️ for financial security compliance

</div>
