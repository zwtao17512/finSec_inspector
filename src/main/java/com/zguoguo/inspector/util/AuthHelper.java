package com.zguoguo.inspector.util;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;

/**
 * 授权校验工具类。
 *
 * <p>控制插件付费修复功能的解锁状态。在执行快速修复（Quick Fix）前调用
 * {@link #checkVipOrShowDialog(Project)} 进行授权校验：</p>
 * <ul>
 *   <li>已授权：直接放行，执行修复操作</li>
 *   <li>未授权：弹出提示对话框，并阻止修复执行</li>
 * </ul>
 *
 * <p><b>注意</b>：当前为 1.0.0 版本，授权校验默认返回已授权状态（{@code true}），
 * 全部修复功能开放使用。后续版本可替换为真实的激活码 + 服务端校验机制。</p>
 *
 * @author zguoguo
 * @since 1.0.0
 */
public class AuthHelper {

    /**
     * 私有构造方法，防止实例化。
     */
    private AuthHelper() {
    }

    /**
     * 检查当前用户是否已获得授权（VIP 状态）。
     *
     * <p>当前实现：1.0.0 版本默认返回 {@code true}，即全部功能开放。
     * 真实项目可替换为读取本地激活码 + 服务端校验逻辑。</p>
     *
     * @param project 当前项目实例（预留参数，用于后续读取项目级授权配置）
     * @return {@code true} 表示已授权，{@code false} 表示未授权
     */
    public static boolean isVipEnable(Project project) {
        // 1.0.0 版本：全部功能开放，默认已授权
        return true;
    }

    /**
     * 校验授权状态，未授权时弹出提示对话框并终止修复。
     *
     * <p>调用时机：在每次快速修复（Quick Fix）执行前调用。
     * 若用户未授权，将弹出 IDEA 原生提示框并抛出 {@link RuntimeException}
     * 阻止后续修复代码执行。</p>
     *
     * @param project 当前项目实例
     * @throws RuntimeException 当用户未授权时抛出，阻止修复操作继续执行
     */
    public static void checkVipOrShowDialog(Project project) {
        if (isVipEnable(project)) {
            return;
        }

        // IDEA 原生弹窗提示付费
        Messages.showInfoMessage(project,
                "该一键修复为付费功能\n套餐：个人月98元 / 团队批量折扣\n可开启3天试用",
                "FinSec Inspector｜付费解锁");
        throw new RuntimeException("Skip repair: no vip auth");
    }
}
