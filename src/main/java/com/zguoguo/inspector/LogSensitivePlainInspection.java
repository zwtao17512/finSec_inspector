package com.zguoguo.inspector;

import com.intellij.codeInspection.AbstractBaseJavaLocalInspectionTool;
import com.intellij.codeInspection.LocalQuickFix;
import com.intellij.codeInspection.ProblemDescriptor;
import com.intellij.codeInspection.ProblemHighlightType;
import com.intellij.openapi.project.Project;
import com.intellij.psi.*;
import com.intellij.codeInspection.InspectionManager;
import com.intellij.psi.util.PsiTreeUtil;
import com.zguoguo.inspector.util.AuthHelper;
import com.zguoguo.inspector.util.PsiHelper;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 规则4：日志敏感明文检测。
 *
 * <p><b>检测目标</b>：日志输出中禁止直接打印身份证号、银行卡号等敏感明文数据，
 * 必须先进行脱敏处理后再输出。</p>
 *
 * <p><b>监管依据</b>：</p>
 * <ul>
 *   <li>《网络安全等级保护基本要求》等保三级 — 日志不能输出用户敏感原始数据</li>
 *   <li>《个人信息保护法》— 个人信息处理活动记录要求</li>
 * </ul>
 *
 * <p><b>检测逻辑</b>：</p>
 * <ol>
 *   <li>遍历方法体内所有方法调用，识别日志输出调用（log.info / log.error 等）</li>
 *   <li>检查日志调用的每个参数是否包含身份证号或银行卡号明文</li>
 *   <li>若包含敏感明文，产生 WARNING 级别告警</li>
 * </ol>
 *
 * <p><b>快速修复</b>：将日志参数中的敏感数字替换为 {@code ******} 脱敏标记。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public class LogSensitivePlainInspection extends AbstractBaseJavaLocalInspectionTool {

    /**
     * 检查方法体内是否存在日志输出敏感明文的代码。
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
        PsiCodeBlock body = method.getBody();
        if (body == null) {
            return null;
        }

        List<ProblemDescriptor> problems = new ArrayList<>();
        Collection<PsiMethodCallExpression> calls = PsiTreeUtil.findChildrenOfType(body, PsiMethodCallExpression.class);

        for (PsiMethodCallExpression call : calls) {
            // 跳非日志调用
            if (!PsiHelper.isLogCall(call)) {
                continue;
            }

            // 检查每个参数是否包含敏感明文
            PsiExpression[] args = call.getArgumentList().getExpressions();
            for (PsiExpression arg : args) {
                if (PsiHelper.containSensitivePlainText(arg.getText())) {
                    String warnText = "【合规告警】日志中包含身份证/银行卡明文，请脱敏后输出";
                    ProblemDescriptor pd = manager.createProblemDescriptor(
                            arg,
                            warnText,
                            isOnTheFly,
                            new LocalQuickFix[]{new Fix_LogMask()},
                            ProblemHighlightType.WARNING
                    );
                    problems.add(pd);
                }
            }
        }

        return problems.isEmpty() ? null : problems.toArray(new ProblemDescriptor[0]);
    }

    /**
     * 快速修复：将日志参数中的身份证号、银行卡号替换为 {@code ******} 脱敏标记。
     *
     * <p>修复示例：{@code log.info("card=" + "6225881234567890")}
     * → {@code log.info("card=" + "******")}</p>
     */
    public static class Fix_LogMask implements LocalQuickFix {

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getName() {
            return "脱敏日志中的敏感明文";
        }

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getFamilyName() {
            return getName();
        }

        /**
         * 执行修复操作：校验授权后将敏感数字替换为脱敏标记。
         *
         * @param project    当前项目实例
         * @param descriptor 问题描述符，包含告警位置信息
         */
        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            AuthHelper.checkVipOrShowDialog(project);

            PsiElement element = descriptor.getPsiElement();
            if (!(element instanceof PsiExpression)) {
                return;
            }

            PsiExpression arg = (PsiExpression) element;
            String originalText = arg.getText();
            String maskedText = PsiHelper.maskSensitiveDigits(originalText);
            if (maskedText.equals(originalText)) {
                return;
            }

            // 使用 PSI 工厂重建表达式并替换
            PsiElementFactory factory = JavaPsiFacade.getInstance(project).getElementFactory();
            try {
                PsiExpression newExpr = factory.createExpressionFromText(maskedText, arg);
                arg.replace(newExpr);
            } catch (Exception e) {
                // 复杂表达式无法自动重建，静默跳过
            }
        }
    }
}
