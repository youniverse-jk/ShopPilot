package com.shoppilot.common.application;

import com.shoppilot.common.exception.FeatureNotImplementedException;

/**
 * Controller 脚手架使用的未实现能力基类。
 *
 * <p>仅用于明确返回 501，防止模拟数据冒充真实业务结果。对应应用能力实现后应移除方法中的占位异常，不能把本类
 * 当作长期业务抽象。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
public abstract class PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：为尚未进入业务实现阶段的应用方法构造统一异常，禁止使用模拟数据冒充真实结果。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param featureCode 未实现能力标识
     * @return 用于立即抛出的未实现异常
     */
    protected FeatureNotImplementedException notImplemented(String featureCode) {
        return new FeatureNotImplementedException(featureCode);
    }
}
