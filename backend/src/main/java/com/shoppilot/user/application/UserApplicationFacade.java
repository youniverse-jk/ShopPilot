package com.shoppilot.user.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 当前认证用户安全视图的应用层占位门面。
 *
 * <p>后续实现必须读取服务端安全上下文，并对手机号、地址等敏感字段做最小化返回和脱敏。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class UserApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接当前用户查询，等待可信认证上下文和用户查询逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 当前用户安全视图
     */
    public Object currentUser() {
        throw notImplemented("user.current-user");
    }
}
