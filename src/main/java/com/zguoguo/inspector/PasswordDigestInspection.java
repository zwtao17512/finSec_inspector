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

import java.util.ArrayList;
import java.util.List;

/**
 * 规则2：密码哈希算法安全检测。
 *
 * <p><b>检测目标</b>：禁止使用 MD5 / SHA-1 等弱哈希算法处理用户密码，
 * 必须使用 SM3 或 BCrypt 加盐哈希算法。</p>
 *
 * <p><b>监管依据</b>：</p>
 * <ul>
 *   <li>《网络安全等级保护基本要求》等保三级 — 密码安全要求</li>
 *   <li>GM/T 0008 安全密码算法使用规范</li>
 * </ul>
 *
 * <p><b>检测逻辑</b>：</p>
 * <ol>
 *   <li>仅扫描方法名或方法体中包含 "password" / "pwd" 关键词的方法</li>
 *   <li>通过 PSI 遍历查找 {@code MessageDigest.getInstance(...)} 调用</li>
 *   <li>若第一个参数为弱哈希算法字面量（MD5、SHA-1、SHA1），产生 ERROR 级别告警</li>
 * </ol>
 *
 * <p><b>快速修复</b>：将弱哈希算法参数替换为 SM3。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public class PasswordDigestInspection extends AbstractBaseJavaLocalInspectionTool {

    /**
     * 检查方法体内是否存在使用弱哈希算法处理密码的代码。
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

        // 仅扫描密码相关方法（方法名或方法体文本中包含 password/pwd，不区分大小写）
        String lowerText = method.getText().toLowerCase();
        if (!lowerText.contains("password") && !lowerText.contains("pwd")) {
            return null;
        }

        List<ProblemDescriptor> problems = new ArrayList<>();

        // 通过 PSI 遍历查找 MessageDigest.getInstance 调用
        List<PsiMethodCallExpression> calls = PsiHelper.findMethodCalls(body, "MessageDigest", "getInstance");
        for (PsiMethodCallExpression call : calls) {
            PsiExpression[] args = call.getArgumentList().getExpressions();
            if (args.length == 0) {
                continue;
            }

            // 第一个参数必须是字符串字面量
            if (!(args[0] instanceof PsiLiteralExpression)) {
                continue;
            }
            Object value = ((PsiLiteralExpression) args[0]).getValue();
            if (!(value instanceof String)) {
                continue;
            }

            String algo = (String) value;
            if (!PsiHelper.isWeakDigest(algo)) {
                continue;
            }

            String warnText = "【高危】禁止使用 " + algo + " 处理用户密码，请使用 SM3 或 BCrypt 加盐哈希";
            ProblemDescriptor pd = manager.createProblemDescriptor(
                    call,
                    warnText,
                    isOnTheFly,
                    new LocalQuickFix[]{new Fix_ReplaceWeakDigest()},
                    ProblemHighlightType.ERROR
            );
            problems.add(pd);
        }

        return problems.isEmpty() ? null : problems.toArray(new ProblemDescriptor[0]);
    }

    /**
     * 快速修复：将弱哈希算法参数替换为 SM3 国密算法。
     *
     * <p>修复示例：{@code MessageDigest.getInstance("MD5")} →
     * {@code MessageDigest.getInstance("SM3")}</p>
     */
    public static class Fix_ReplaceWeakDigest implements LocalQuickFix {

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getName() {
            return "替换为 SM3 安全哈希算法";
        }

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getFamilyName() {
            return getName();
        }

        /**
         * 执行修复操作：校验授权后将弱哈希算法参数替换为 SM3。
         *
         * @param project    当前项目实例
         * @param descriptor 问题描述符，包含告警位置信息
         */
        @Override
        public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
            AuthHelper.checkVipOrShowDialog(project);

            PsiElement element = descriptor.getPsiElement();
            if (!(element instanceof PsiMethodCallExpression)) {
                return;
            }

            PsiMethodCallExpression call = (PsiMethodCallExpression) element;
            PsiExpression[] args = call.getArgumentList().getExpressions();
            if (args.length == 0) {
                return;
            }

            // 使用 PSI 工厂创建新的字符串字面量并替换原参数
            PsiElementFactory factory = JavaPsiFacade.getInstance(project).getElementFactory();
            PsiExpression newArg = factory.createExpressionFromText("\"SM3\"", args[0]);
            args[0].replace(newArg);
        }
    }
}
