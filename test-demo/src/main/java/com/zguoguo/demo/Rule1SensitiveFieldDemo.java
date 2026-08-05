package com.zguoguo.demo;

import javax.persistence.Entity;
import com.zguoguo.demo.annotation.SensitiveEncrypt;
import com.zguoguo.demo.annotation.SensitiveType;

/**
 * 规则1测试：敏感字段合规检测
 *
 * 预期效果（安装插件后打开此文件）：
 * - badIdCard、badBankCard、badPhone 三个字段会触发【合规告警】黄色波浪线
 * - goodIdCard、goodBankCard 已加 @SensitiveEncrypt，不会告警
 * - normalField 字段名不敏感，不会告警
 */
@Entity
public class Rule1SensitiveFieldDemo {

    // ===== 以下字段会触发告警（缺少 @SensitiveEncrypt） =====

    private String badIdCard;       // 触发：身份证字段未脱敏
    private String badBankCard;     // 触发：银行卡字段未脱敏
    private String badPhone;        // 触发：手机号字段未脱敏
    private String badMobile;       // 触发：手机号字段未脱敏
    private String badCreditCard;   // 触发：信用卡字段未脱敏

    // ===== 以下字段合规（已加 @SensitiveEncrypt） =====

    @SensitiveEncrypt(type = SensitiveType.ID_CARD)
    private String goodIdCard;

    @SensitiveEncrypt(type = SensitiveType.BANK_CARD)
    private String goodBankCard;

    // ===== 不敏感字段，不会告警 =====

    private String userName;
    private Integer age;
}
