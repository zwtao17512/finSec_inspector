package com.zguoguo.inspector.util;

import com.intellij.psi.*;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * PSI 通用工具类。
 *
 * <p>为插件的 5 条检测规则提供统一的 PSI 结构操作能力，包括：</p>
 * <ul>
 *   <li>敏感字段识别与类型推断</li>
 *   <li>注解检测与添加</li>
 *   <li>JPA 实体类判断</li>
 *   <li>方法调用查找与过滤</li>
 *   <li>日志调用识别</li>
 *   <li>敏感明文检测与脱敏</li>
 *   <li>弱哈希算法判断</li>
 * </ul>
 *
 * <p>所有方法均为静态方法，无状态，线程安全。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public final class PsiHelper {

    // ==================== 常量定义 ====================

    /** 敏感字段名关键词正则（不区分大小写）：身份证、银行卡、信用卡、手机号 */
    private static final Pattern SENSITIVE_FIELD_PATTERN = Pattern.compile(
            "idCard|bankCard|creditCard|phone|mobile", Pattern.CASE_INSENSITIVE);

    /** 身份证号正则：18位（前17位数字 + 末位数字或X） */
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("\\d{17}[0-9Xx]");

    /** 银行卡号正则：16~19位连续数字 */
    private static final Pattern BANK_CARD_PATTERN = Pattern.compile("\\d{16,19}");

    /** 弱哈希算法名称集合：MD5、SHA-1、SHA1 */
    private static final Set<String> WEAK_DIGESTS = Set.of("MD5", "SHA-1", "SHA1");

    /** 常见日志方法名集合：info、error、warn、debug、trace */
    private static final Set<String> LOG_METHODS = Set.of("info", "error", "warn", "debug", "trace");

    // ==================== 构造方法 ====================

    /**
     * 私有构造方法，防止实例化。
     */
    private PsiHelper() {
    }

    // ==================== 字段检测 ====================

    /**
     * 判断字段名是否属于敏感字段。
     *
     * <p>匹配关键词（不区分大小写）：idCard、bankCard、creditCard、phone、mobile</p>
     *
     * @param field 待检查的 PSI 字段
     * @return {@code true} 表示字段名匹配敏感字段关键词
     */
    public static boolean isSensitiveField(PsiField field) {
        String name = field.getName();
        return name != null && SENSITIVE_FIELD_PATTERN.matcher(name).find();
    }

    /**
     * 根据字段名推断敏感数据类型，用于生成 {@code @SensitiveEncrypt} 注解参数。
     *
     * <p>推断规则：</p>
     * <pre>
     *   idCard / idNo    → SensitiveType.ID_CARD
     *   bankCard / bankNo → SensitiveType.BANK_CARD
     *   phone / mobile   → SensitiveType.PHONE
     *   其他（默认）       → SensitiveType.ID_CARD
     * </pre>
     *
     * @param fieldName 字段名
     * @return 敏感类型枚举表达式字符串，如 {@code "SensitiveType.ID_CARD"}
     */
    public static String inferSensitiveType(String fieldName) {
        if (fieldName == null) {
            return "SensitiveType.ID_CARD";
        }
        String lower = fieldName.toLowerCase();
        if (lower.contains("idcard") || lower.contains("idno")) {
            return "SensitiveType.ID_CARD";
        }
        if (lower.contains("bankcard") || lower.contains("bankno")) {
            return "SensitiveType.BANK_CARD";
        }
        if (lower.contains("phone") || lower.contains("mobile")) {
            return "SensitiveType.PHONE";
        }
        return "SensitiveType.ID_CARD";
    }

    // ==================== 注解操作 ====================

    /**
     * 判断 PSI 元素是否存在指定注解。
     *
     * <p>同时支持全限定名（如 {@code javax.persistence.Entity}）和
     * 简单名（如 {@code Entity}）两种匹配方式。</p>
     *
     * @param element  待检查的 PSI 元素（字段、方法、类等），可为 null
     * @param annoName 注解名称（全限定名或简单名）
     * @return {@code true} 表示元素上存在该注解
     */
    public static boolean hasAnnotation(@Nullable PsiModifierListOwner element, @NotNull String annoName) {
        if (element == null) {
            return false;
        }
        PsiModifierList modifierList = element.getModifierList();
        if (modifierList == null) {
            return false;
        }

        // 先按全限定名查找
        if (modifierList.findAnnotation(annoName) != null) {
            return true;
        }

        // 再按简单名查找（findAnnotation 只匹配全限定名）
        for (PsiAnnotation anno : modifierList.getAnnotations()) {
            String qname = anno.getQualifiedName();
            if (qname != null) {
                String simple = qname.substring(qname.lastIndexOf('.') + 1);
                if (simple.equals(annoName)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 给 PSI 元素（字段、方法等）添加注解。
     *
     * <p>注意：{@link PsiModifierList#addAnnotation(String)} 会自动补 {@code "@"}，
     * 此方法会先去掉前导 {@code "@"}，因此调用方可以安全地传入
     * {@code "@Foo(x=1)"} 或 {@code "Foo(x=1)"} 两种格式。</p>
     *
     * @param element  目标 PSI 元素
     * @param annoText 注解文本，如 {@code "@SensitiveEncrypt(type = SensitiveType.ID_CARD)"}
     */
    public static void addAnnotation(@NotNull PsiModifierListOwner element, @NotNull String annoText) {
        PsiModifierList modifierList = element.getModifierList();
        if (modifierList == null) {
            return;
        }
        String text = annoText.startsWith("@") ? annoText.substring(1) : annoText;
        modifierList.addAnnotation(text);
    }

    // ==================== JPA 检测 ====================

    /**
     * 判断类是否标注了 {@code @Entity}（JPA 实体类）。
     *
     * @param psiClass 待检查的 PSI 类元素，可为 null
     * @return {@code true} 表示该类为 JPA 实体类
     */
    public static boolean isJpaEntityClass(@Nullable PsiClass psiClass) {
        return hasAnnotation(psiClass, "javax.persistence.Entity");
    }

    // ==================== 方法调用查找 ====================

    /**
     * 在指定 PSI 子树中查找方法调用，支持按限定符和方法名过滤。
     *
     * @param root          搜索根节点（通常是方法体 {@link PsiCodeBlock}）
     * @param qualifierText 限定符文本，如 {@code "MessageDigest"}；{@code null} 表示不过滤
     * @param methodName    方法名，如 {@code "getInstance"}；{@code null} 表示不过滤
     * @return 匹配的方法调用列表，无匹配时返回空列表
     */
    public static List<PsiMethodCallExpression> findMethodCalls(@Nullable PsiElement root,
                                                                 @Nullable String qualifierText,
                                                                 @Nullable String methodName) {
        List<PsiMethodCallExpression> result = new ArrayList<>();
        if (root == null) {
            return result;
        }

        Collection<PsiMethodCallExpression> calls =
                PsiTreeUtil.findChildrenOfType(root, PsiMethodCallExpression.class);
        for (PsiMethodCallExpression call : calls) {
            PsiReferenceExpression methodExpr = call.getMethodExpression();

            // 方法名过滤
            if (methodName != null && !methodName.equals(methodExpr.getReferenceName())) {
                continue;
            }

            // 限定符过滤（支持 MessageDigest 和 java.security.MessageDigest 两种写法）
            if (qualifierText != null) {
                PsiExpression qualifier = methodExpr.getQualifierExpression();
                if (qualifier == null) {
                    continue;
                }
                String qText = qualifier.getText();
                if (!qText.equals(qualifierText) && !qText.endsWith("." + qualifierText)) {
                    continue;
                }
            }

            result.add(call);
        }
        return result;
    }

    /**
     * 判断方法调用是否为日志输出调用。
     *
     * <p>判断逻辑：方法名属于 {@code info/error/warn/debug/trace} 之一，
     * 且调用限定符文本包含 {@code log} 或 {@code logger}（不区分大小写）。
     * 通过 PSI 结构判断，不依赖文本正则匹配。</p>
     *
     * @param call 待检查的方法调用表达式
     * @return {@code true} 表示该调用为日志输出
     */
    public static boolean isLogCall(@NotNull PsiMethodCallExpression call) {
        PsiReferenceExpression methodExpr = call.getMethodExpression();
        String name = methodExpr.getReferenceName();
        if (name == null || !LOG_METHODS.contains(name)) {
            return false;
        }

        PsiExpression qualifier = methodExpr.getQualifierExpression();
        if (qualifier == null) {
            return false;
        }

        String qText = qualifier.getText().toLowerCase();
        return qText.contains("log") || qText.contains("logger");
    }

    // ==================== 敏感文本检测 ====================

    /**
     * 判断文本是否包含身份证号或银行卡号明文。
     *
     * <p>匹配规则：</p>
     * <ul>
     *   <li>身份证号：18位（前17位数字 + 末位数字或X）</li>
     *   <li>银行卡号：16~19位连续数字</li>
     * </ul>
     *
     * @param text 待检查的文本，可为 null
     * @return {@code true} 表示文本中包含敏感明文
     */
    public static boolean containSensitivePlainText(@Nullable String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return ID_CARD_PATTERN.matcher(text).find() || BANK_CARD_PATTERN.matcher(text).find();
    }

    /**
     * 将文本中的身份证号、银行卡号替换为 {@code ******} 脱敏标记。
     *
     * @param text 原始文本，可为 null
     * @return 脱敏后的文本；输入为 null 时返回 null
     */
    public static String maskSensitiveDigits(@Nullable String text) {
        if (text == null) {
            return null;
        }
        text = ID_CARD_PATTERN.matcher(text).replaceAll("******");
        text = BANK_CARD_PATTERN.matcher(text).replaceAll("******");
        return text;
    }

    // ==================== 弱哈希检测 ====================

    /**
     * 判断算法名称是否为弱哈希算法。
     *
     * <p>弱哈希算法列表（不区分大小写）：MD5、SHA-1、SHA1</p>
     *
     * @param algo 算法名称，可为 null
     * @return {@code true} 表示该算法为弱哈希算法
     */
    public static boolean isWeakDigest(@Nullable String algo) {
        if (algo == null) {
            return false;
        }
        return WEAK_DIGESTS.contains(algo.toUpperCase());
    }
}
