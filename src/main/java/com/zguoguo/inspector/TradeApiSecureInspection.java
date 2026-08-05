package com.zguoguo.inspector;

import com.intellij.codeInspection.AbstractBaseJavaLocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.openapi.project.Project;
import com.intellij.psi.*;
import com.intellij.codeInspection.InspectionManager;
import com.zguoguo.inspector.util.AuthHelper;
import com.zguoguo.inspector.util.PsiHelper;
import org.jetbrains.annotations.NotNull;

/**
 * 规则3：交易接口传输安全检测。
 *
 * <p><b>检测目标</b>：资金/交易类 POST 接口必须标注
 * {@code @SecureTransfer(ssl=true)} 传输安全注解，确保敏感业务数据通过加密通道传输。</p>
 *
 * <p><b>监管依据</b>：</p>
 * <ul>
 *   <li>《网络安全法》— 敏感业务数据禁止裸 HTTP 传输</li>
 *   <li>《网络数据安全管理条例》— 数据传输加密要求</li>
 * </ul>
 *
 * <p><b>检测逻辑</b>：</p>
 * <ol>
 *   <li>判断方法是否标注 {@code @PostMapping}，或方法所属类名是否包含 "Trade"</li>
 *   <li>若方法未标注 {@code @SecureTransfer} 注解，产生 WARNING 级别告警</li>
 * </ol>
 *
 * <p><b>快速修复</b>：为方法添加
 * {@code @SecureTransfer(ssl = true, encryptAlgorithm = "SM4")} 注解。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public class TradeApiSecureInspection extends AbstractBaseJavaLocalInspectionTool {

    /**
     * 检查方法是否满足交易接口传输安全要求。
     *
     * @param method      被检查的 PSI 方法元素
     * @param manager     检查管理器，用于创建问题描述符
     * @param isOnTheFly  是否为实时检查
     * @return 包含问题描述符的数组，无问题时返回 null
     */
    @Override
    public ProblemDescriptor[] checkMethod(@NotNull PsiMethod method,
                                           @NotNull InspectionManager manager,
                                           boolean isOnTheFly) {
        // 条件1：方法标注了 @PostMapping，或所属类名包含 "Trade"
        boolean isPostApi = PsiHelper.hasAnnotation(method, "PostMapping");
        PsiClass cls = method.getContainingClass();
        boolean isTradeCtrl = cls != null && cls.getName() != null && cls.getName().contains("Trade");

        if (!isPostApi && !isTradeCtrl) {
            return null;
        }

        // 条件2：已标注 @SecureTransfer 注解则视为合规，跳过
        if (PsiHelper.hasAnnotation(method, "SecureTransfer")) {
            return null;
        }

        // 高亮元素：优先使用方法名标识符，回退到整个方法声明
        PsiElement highlight = method.getNameIdentifier();
        if (highlight == null) {
            highlight = method;
        }

        String warnText = "【合规告警】资金/敏感接口缺少 @SecureTransfer(ssl=true) 传输安全注解";
        ProblemDescriptor pd = manager.createProblemDescriptor(
                highlight,
                warnText,
                isOnTheFly,
                new LocalQuickFix[]{new Fix_AddSecureAnno()},
                ProblemHighlightType.WARNING
        );
        return new ProblemDescriptor[]{pd};
    }

    /**
     * 快速修复：为交易接口方法添加 {@code @SecureTransfer} 传输安全注解。
     *
     * <p>修复后注解内容为：
     * {@code @SecureTransfer(ssl = true, encryptAlgorithm = "SM4")}</p>
     */
    public static class Fix_AddSecureAnno implements LocalQuickFix {

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getName() {
            return "添加 @SecureTransfer 传输安全注解";
        }

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getFamilyName() {
            return getName();
        }

        /**
         * 执行修复操作：校验授权后为方法添加传输安全注解。
         *
         * @param project    当前项目实例
         * @param descriptor 问题描述符，包含告警位置信息
         */
        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            AuthHelper.checkVipOrShowDialog(project);

            PsiElement element = descriptor.getPsiElement();
            PsiMethod method = resolveMethod(element);
            if (method == null) {
                return;
            }

            PsiHelper.addAnnotation(method, "@SecureTransfer(ssl = true, encryptAlgorithm = \"SM4\")");
        }

        /**
         * 从高亮元素向上导航查找 {@link PsiMethod}。
         *
         * @param element 高亮的 PSI 元素（可能是方法名标识符或方法声明本身）
         * @return 对应的 PsiMethod，未找到时返回 null
         */
        private static PsiMethod resolveMethod(PsiElement element) {
            if (element instanceof PsiMethod) {
                return (PsiMethod) element;
            }
            PsiElement parent = element.getParent();
            return parent instanceof PsiMethod ? (PsiMethod) parent : null;
        }
    }
}
