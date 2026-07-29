package com.shoppilot.approval.controller;

import com.shoppilot.approval.application.ApprovalApplicationFacade;
import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.common.application.ApplicationResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审批角色使用的管理端 HTTP 入口。
 *
 * <p>类级权限只提供第一道门槛；应用层仍须校验审批任务可见范围、状态和乐观锁版本。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin/approvals")
@PreAuthorize("hasAnyRole('APPROVER', 'ADMIN')")
public class ApprovalController {

    private final ApprovalApplicationFacade approvalApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入审批应用 Facade，建立管理端审批 Controller 到应用层的单向调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public ApprovalController(ApprovalApplicationFacade approvalApplicationFacade) {
        this.approvalApplicationFacade = approvalApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用审批应用层查询当前审批角色可见的审批任务分页。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Object>> approvals(
            @RequestParam(required = false) @Size(max = 32) String status,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(
                approvalApplicationFacade.approvals(status, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用审批应用层查询脱敏且不可变的审批任务详情。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param approvalNo 外部审批号
     * @return 审批详情
     */
    @GetMapping("/{approvalNo}")
    public ResponseEntity<ApiResponse<Object>> approval(
            @PathVariable @Size(max = 32) String approvalNo) {
        return ResponseEntity.ok(ApiResponse.success(
                approvalApplicationFacade.approval(approvalNo)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用审批应用层按版本提交审批决定并返回同步或异步恢复状态。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/{approvalNo}/decisions")
    public ResponseEntity<ApiResponse<Object>> decide(
            @PathVariable @Size(max = 32) String approvalNo,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody ApprovalDecisionRequest request) {
        ApplicationResult result = approvalApplicationFacade.decide(
                approvalNo,
                idempotencyKey,
                request.decision(),
                request.reason(),
                request.expectedVersion());
        HttpStatus status = result.accepted() ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ApiResponse.success(result.data()));
    }

    /**
     * 审批决定请求。
     *
     * @param decision 结构化审批决定
     * @param reason 审批理由
     * @param expectedVersion 审批记录的期望版本
     */
    public record ApprovalDecisionRequest(
            @NotBlank @Size(max = 32) String decision,
            @NotBlank @Size(max = 1000) String reason,
            @NotNull @Min(0) Long expectedVersion) {
    }
}
