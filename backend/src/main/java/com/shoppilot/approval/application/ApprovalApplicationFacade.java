package com.shoppilot.approval.application;

import com.shoppilot.common.application.ApplicationResult;
import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 人工审批查询与决策接口的应用层占位门面。
 *
 * <p>审批权限、状态迁移和工作流恢复必须由确定性规则处理；模型建议不得替代真实审批决定。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class ApprovalApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接审批列表查询，等待角色范围和游标逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 审批状态筛选条件
     * @param pageSize 单页数量上限
     * @param cursor 不透明分页游标
     * @return 当前审批角色可见的审批分页
     */
    public Object approvals(String status, int pageSize, String cursor) {
        throw notImplemented("approval.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接审批详情查询，等待权限和脱敏快照逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param approvalNo 外部审批号
     * @return 经权限检查及脱敏后的审批详情
     */
    public Object approval(String approvalNo) {
        throw notImplemented("approval.detail");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接审批决定，等待版本更新、事件追加和工作流恢复逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param approvalNo 外部审批号
     * @param idempotencyKey 幂等键
     * @param decision 结构化审批决定
     * @param reason 审批理由
     * @param expectedVersion 审批记录的期望版本
     * @return 决策后的审批及工作流状态；异步恢复时应标记为 accepted
     */
    public ApplicationResult decide(
            String approvalNo,
            String idempotencyKey,
            String decision,
            String reason,
            long expectedVersion) {
        throw notImplemented("approval.decide");
    }
}
