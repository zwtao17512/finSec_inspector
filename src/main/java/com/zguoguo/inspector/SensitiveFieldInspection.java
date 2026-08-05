package com.zguoguo.inspector;

import com.intellij.codeInspection.AbstractBaseJavaLocalInspectionTool;
import com.intellij.codeInspection.InspectionManager;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;
import com.zguoguo.inspector.util.AuthHelper;
import com.zguoguo.inspector.util.PsiHelper;
import org.jetbrains.annotations.NotNull;

/**
 * 规则1：金融实体类敏感字段合规检测。
 *
 * <p><b>检测目标</b>：JPA 实体类（标注 {@code @Entity}）中，身份证号、银行卡号、
 * 手机号等敏感字段必须标注 {@code @SensitiveEncrypt} 脱敏注解。</p>
 *
 * <p><b>监管依据</b>：</p>
 * <ul>
 *   <li>《网络安全等级保护基本要求》等保三级 — 数据保密性要求</li>
 *   <li>JR/T 0092 金融数据安全规范 — 敏感数据存储加密</li>
 * </ul>
 *
 * <p><b>检测逻辑</b>：</p>
 * <ol>
 *   <li>判断字段所属类是否为 JPA 实体类（通过 {@code @Entity} 注解识别）</li>
 *   <li>判断字段名是否匹配敏感字段关键词（idCard、bankCard、phone 等）</li>
 *   <li>若字段未标注 {@code @SensitiveEncrypt} 注解，则产生 WARNING 级别告警</li>
 * </ol>
 *
 * <p><b>快速修复</b>：根据字段名自动推断敏感类型，添加对应的
 * {@code @SensitiveEncrypt(type = SensitiveType.XXX)} 注解。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public class SensitiveFieldInspection extends AbstractBaseJavaLocalInspectionTool {

    /**
     * 检查单个字段是否符合敏感数据脱敏合规要求。
     *
     * @param field       被检查的 PSI 字段元素
     * @param manager     检查管理器，用于创建问题描述符
     * @param isOnTheFly  是否为实时检查（true=编辑时实时触发，false=批量分析时触发）
     * @return 包含问题描述符的数组，无问题时返回 null
     */
    @Override
    public ProblemDescriptor[] checkField(@NotNull PsiField field,
                                          @NotNull InspectionManager manager,
                                          boolean isOnTheFly) {
        // 步骤1：确认字段所属类为 JPA 实体类
        PsiClass containingClass = field.getContainingClass();
        if (containingClass == null || !PsiHelper.isJpaEntityClass(containingClass)) {
            return null;
        }

        // 步骤2：确认字段属于敏感字段
        if (!PsiHelper.isSensitiveField(field)) {
            return null;
        }

        // 步骤3：若已标注 @SensitiveEncrypt 注解则视为合规，跳过
        if (PsiHelper.hasAnnotation(field, "SensitiveEncrypt")) {
            return null;
        }

        // 高亮元素：优先使用字段名标识符，回退到整个字段声明
        PsiElement highlight = field.getNameIdentifier();
        if (highlight == null) {
            highlight = field;
        }

        String warnText = "【合规告警】敏感字段「" + field.getName()
                + "」缺少 @SensitiveEncrypt 脱敏注解";

        ProblemDescriptor pd = manager.createProblemDescriptor(
                highlight,
                warnText,
                isOnTheFly,
                new LocalQuickFix[]{new Fix_AddSensitiveAnno()},
                ProblemHighlightType.WARNING
        );
        return new ProblemDescriptor[]{pd};
    }

    /**
     * 快速修复：根据字段名自动推断敏感类型并添加 {@code @SensitiveEncrypt} 脱敏注解。
     *
     * <p>推断规则：</p>
     * <ul>
     *   <li>字段名含 idCard / idNo → {@code SensitiveType.ID_CARD}</li>
     *   <li>字段名含 bankCard / bankNo → {@code SensitiveType.BANK_CARD}</li>
     *   <li>字段名含 phone / mobile → {@code SensitiveType.PHONE}</li>
     * </ul>
     */
    public static class Fix_AddSensitiveAnno implements LocalQuickFix {

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getName() {
            return "自动添加 @SensitiveEncrypt 脱敏注解";
        }

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getFamilyName() {
            return getName();
        }

        /**
         * 执行修复操作：校验授权后为字段添加脱敏注解。
         *
         * @param project    当前项目实例
         * @param descriptor 问题描述符，包含告警位置信息
         */
        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            AuthHelper.checkVipOrShowDialog(project);

            // 从描述符安全获取字段元素
            PsiElement element = descriptor.getPsiElement();
            PsiField field = resolveField(element);
            if (field == null) {
                return;
            }

            String sensitiveType = PsiHelper.inferSensitiveType(field.getName());
            PsiHelper.addAnnotation(field, "@SensitiveEncrypt(type = " + sensitiveType + ")");
        }

        /**
         * 从高亮元素向上导航查找 {@link PsiField}。
         *
         * @param element 高亮的 PSI 元素（可能是字段名标识符或字段声明本身）
         * @return 对应的 PsiField，未找到时返回 null
         */
        private static PsiField resolveField(PsiElement element) {
            if (element instanceof PsiField) {
                return (PsiField) element;
            }
            PsiElement parent = element.getParent();
            return parent instanceof PsiField ? (PsiField) parent : null;
        }
    }
}
