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
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 规则5：JDBC 硬编码账号密码检测。
 *
 * <p><b>检测目标</b>：禁止在 Java 代码中硬编码 JDBC 连接账号密码，
 * 应迁移至配置文件或配置中心统一管理。</p>
 *
 * <p><b>监管依据</b>：</p>
 * <ul>
 *   <li>《网络安全等级保护基本要求》等保三级 — 身份鉴别信息安全管理</li>
 *   <li>《数据安全法》— 数据安全保护技术要求</li>
 * </ul>
 *
 * <p><b>检测逻辑</b>：</p>
 * <ol>
 *   <li>遍历方法体内所有方法调用，精确匹配 {@code DriverManager.getConnection(...)} 调用</li>
 *   <li>检查第2、3个参数（用户名、密码）是否为字符串字面量</li>
 *   <li>若为字面量则产生 ERROR 级别告警</li>
 * </ol>
 *
 * <p><b>快速修复</b>：将硬编码的账号密码替换为
 * {@code System.getProperty(...)} 从配置中读取。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public class JdbcHardCodeInspection extends AbstractBaseJavaLocalInspectionTool {

    /**
     * 检查方法体内是否存在硬编码 JDBC 连接账号密码的代码。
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
            // 通过 PSI 结构精确匹配 DriverManager.getConnection
            PsiReferenceExpression methodExpr = call.getMethodExpression();
            if (!"getConnection".equals(methodExpr.getReferenceName())) {
                continue;
            }
            PsiExpression qualifier = methodExpr.getQualifierExpression();
            if (qualifier == null || !"DriverManager".equals(qualifier.getText())) {
                continue;
            }

            PsiExpression[] args = call.getArgumentList().getExpressions();
            if (args.length < 3) {
                continue;
            }

            // 第2、3参数为账号密码字面量时告警
            if (args[1] instanceof PsiLiteralExpression && args[2] instanceof PsiLiteralExpression) {
                String warnText = "【高危】禁止硬编码数据库账号密码，请迁移至配置文件";
                ProblemDescriptor pd = manager.createProblemDescriptor(
                        call,
                        warnText,
                        isOnTheFly,
                        new LocalQuickFix[]{new Fix_RemoveJdbcHardCode()},
                        ProblemHighlightType.ERROR
                );
                problems.add(pd);
            }
        }

        return problems.isEmpty() ? null : problems.toArray(new ProblemDescriptor[0]);
    }

    /**
     * 快速修复：将硬编码的账号密码替换为 {@code System.getProperty(...)} 从配置中读取。
     *
     * <p>修复示例：</p>
     * <pre>{@code
     * // 修复前
     * DriverManager.getConnection(url, "admin", "123456");
     * // 修复后
     * DriverManager.getConnection(url,
     *     System.getProperty("db.user", ""),
     *     System.getProperty("db.password", ""));
     * }</pre>
     */
    public static class Fix_RemoveJdbcHardCode implements LocalQuickFix {

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getName() {
            return "替换为配置文件读取";
        }

        /** {@inheritDoc} */
        @NotNull
        @Override
        public String getFamilyName() {
            return getName();
        }

        /**
         * 执行修复操作：校验授权后将字面量账号密码替换为配置读取方式。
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
            if (args.length < 3) {
                return;
            }

            PsiElementFactory factory = JavaPsiFacade.getInstance(project).getElementFactory();

            // 替换第2参数：数据库用户名
            if (args[1] instanceof PsiLiteralExpression) {
                PsiExpression newUser = factory.createExpressionFromText(
                        "System.getProperty(\"db.user\", \"\")", args[1]);
                args[1].replace(newUser);
            }

            // 替换第3参数：数据库密码
            if (args[2] instanceof PsiLiteralExpression) {
                PsiExpression newPwd = factory.createExpressionFromText(
                        "System.getProperty(\"db.password\", \"\")", args[2]);
                args[2].replace(newPwd);
            }
        }
    }
}
