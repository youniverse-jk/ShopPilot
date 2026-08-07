package com.shoppilot.integration.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 外部服务商回调的应用层占位门面。
 *
 * <p>原始请求头和报文仅用于验签及幂等识别；验签成功前不得解析为可信业务事件，也不得记录敏感原文。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class ProviderCallbackApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接退款回调，等待提供方原始报文验签、事件幂等和状态推进实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param providerCode 服务商代码，用于选择固定验签策略
     * @param headers 原始请求头；不得直接信任转发身份头
     * @param rawBody 原始报文字节，用于验签；不得写入普通业务日志
     * @return 幂等受理结果
     */
    public Object refundCallback(
            String providerCode,
            Map<String, List<String>> headers,
            byte[] rawBody) {
        throw notImplemented("callback.refund");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接物流回调，等待提供方原始报文验签、事件幂等和轨迹追加实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param providerCode 服务商代码，用于选择固定验签策略
     * @param headers 原始请求头；不得直接信任转发身份头
     * @param rawBody 原始报文字节，用于验签；不得写入普通业务日志
     * @return 幂等受理结果
     */
    public Object logisticsCallback(
            String providerCode,
            Map<String, List<String>> headers,
            byte[] rawBody) {
        throw notImplemented("callback.logistics");
    }
}
