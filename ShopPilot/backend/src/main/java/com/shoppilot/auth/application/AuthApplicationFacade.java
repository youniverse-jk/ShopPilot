package com.shoppilot.auth.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 认证接口的应用层占位门面。
 *
 * <p>当前仅固定 Controller 到后续认证服务之间的调用边界，不签发或吊销真实令牌；未实现能力统一返回
 * {@code FEATURE_NOT_IMPLEMENTED}，避免脚手架阶段产生伪成功结果。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class AuthApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接登录 Controller 调用，等待认证领域逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md
     *
     * @param username 登录名；后续实现必须按认证策略规范化并限流
     * @param password 原始口令；不得写入日志或持久化
     * @return 登录结果
     */
    public Object login(String username, String password) {
        throw notImplemented("auth.login");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接刷新令牌 Controller 调用，等待令牌轮换逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md
     *
     * @param idempotencyKey 幂等键
     * @param refreshToken 刷新令牌；不得写入日志
     * @return Token 轮换结果
     */
    public Object refresh(String idempotencyKey, String refreshToken) {
        throw notImplemented("auth.refresh");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接登出 Controller 调用，等待令牌族吊销逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md
     *
     * @param idempotencyKey 幂等键
     * @param refreshToken 待吊销令牌族对应的刷新令牌；不得写入日志
     * @return 登出结果
     */
    public Object logout(String idempotencyKey, String refreshToken) {
        throw notImplemented("auth.logout");
    }
}
