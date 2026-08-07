package com.shoppilot.aftersales.application;

import com.shoppilot.common.application.ApplicationResult;
import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 高风险业务操作确认、取消与状态查询的应用层占位门面。
 *
 * <p>后续实现必须重新校验资源归属、预览版本、业务状态、确认令牌、审批结果和幂等记录，不能仅信任请求体。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class OperationApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接确认挑战签发，等待归属、版本、令牌摘要和限流逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 待确认的操作标识
     * @param idempotencyKey 幂等键
     * @param previewVersion 用户看到的预览版本
     * @param expectedVersion 操作记录的期望版本
     * @return 一次性确认挑战；令牌明文只允许在响应中返回一次
     */
    public Object issueConfirmationChallenge(
            String operationId,
            String idempotencyKey,
            int previewVersion,
            long expectedVersion) {
        throw notImplemented("operation.confirmation-challenge");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接操作确认，等待重新校验、风险判断、审批和幂等执行逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 待执行的操作标识
     * @param idempotencyKey 幂等键
     * @param previewVersion 用户确认的预览版本
     * @param expectedVersion 操作记录的期望版本
     * @param confirmationToken 一次性确认令牌；不得写入日志
     * @return 确认后的操作状态；进入审批或异步执行时应标记为 accepted
     */
    public ApplicationResult confirm(
            String operationId,
            String idempotencyKey,
            int previewVersion,
            long expectedVersion,
            String confirmationToken) {
        throw notImplemented("operation.confirm");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接操作取消，等待允许动作、版本条件和审计逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 待取消的操作标识
     * @param idempotencyKey 幂等键
     * @param expectedVersion 操作记录的期望版本
     * @param reasonCode 结构化取消原因代码
     * @return 取消后的操作状态
     */
    public Object cancel(
            String operationId,
            String idempotencyKey,
            long expectedVersion,
            String reasonCode) {
        throw notImplemented("operation.cancel");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接 Operation 查询，等待归属校验和状态聚合实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 操作标识
     * @return 对当前用户可见的操作状态
     */
    public Object operation(String operationId) {
        throw notImplemented("operation.detail");
    }
}
