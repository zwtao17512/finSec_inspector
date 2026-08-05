/**
 * FinSec Inspector — 金融等保代码安全检查插件。
 *
 * <p>本包包含 5 条金融数据安全合规检测规则（Inspection），每条规则对应一个
 * {@link com.intellij.codeInspection.AbstractBaseJavaLocalInspectionTool} 子类：</p>
 *
 * <ul>
 *   <li>{@link SensitiveFieldInspection} — 规则1：敏感字段脱敏注解检测</li>
 *   <li>{@link PasswordDigestInspection} — 规则2：密码哈希算法安全检测</li>
 *   <li>{@link TradeApiSecureInspection} — 规则3：交易接口传输安全检测</li>
 *   <li>{@link LogSensitivePlainInspection} — 规则4：日志敏感明文检测</li>
 *   <li>{@link JdbcHardCodeInspection} — 规则5：JDBC 硬编码检测</li>
 * </ul>
 *
 * <p>规则依据：《网络安全等级保护基本要求》等保三级、JR/T 0092 金融数据安全规范。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
package com.zguoguo.inspector;
