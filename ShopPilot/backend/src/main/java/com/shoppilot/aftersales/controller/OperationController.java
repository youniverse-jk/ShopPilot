package com.shoppilot.aftersales.controller;

import com.shoppilot.aftersales.application.OperationApplicationFacade;
import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.common.application.ApplicationResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 已持久化业务操作的确认、取消和查询 HTTP 入口。
 *
 * <p>确认请求中的版本和令牌均为待验证声明；应用层仍须检查归属、状态、审批和幂等条件。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/operations")
public class OperationController {

    private final OperationApplicationFacade operationApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入 Operation 应用 Facade，建立确认、取消和查询入口的应用层调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public OperationController(OperationApplicationFacade operationApplicationFacade) {
        this.operationApplicationFacade = operationApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用操作应用层重新签发一次性确认挑战。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 操作标识
     * @param idempotencyKey 幂等键
     * @param request 挑战签发请求
     * @return 新确认挑战
     */
    @PostMapping("/{operationId}/confirmation-challenges")
    public ResponseEntity<ApiResponse<Object>> issueConfirmationChallenge(
            @PathVariable @Size(max = 32) String operationId,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody ConfirmationChallengeRequest request) {
        return ResponseEntity.ok(ApiResponse.success(operationApplicationFacade
                .issueConfirmationChallenge(
                        operationId,
                        idempotencyKey,
                        request.previewVersion(),
                        request.expectedVersion())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用操作应用层校验确认并同步执行或异步受理业务操作。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 操作标识
     * @param idempotencyKey 幂等键
     * @param request 操作确认请求
     * @return 操作执行或受理结果
     */
    @PostMapping("/{operationId}/confirm")
    public ResponseEntity<ApiResponse<Object>> confirm(
            @PathVariable @Size(max = 32) String operationId,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody ConfirmationRequest request) {
        ApplicationResult result = operationApplicationFacade.confirm(
                operationId,
                idempotencyKey,
                request.previewVersion(),
                request.expectedVersion(),
                request.confirmationToken());
        HttpStatus status = result.accepted() ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ApiResponse.success(result.data()));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用操作应用层按版本和允许动作取消待处理操作。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 操作标识
     * @param idempotencyKey 幂等键
     * @param request 取消请求
     * @return 取消后的操作视图
     */
    @PostMapping("/{operationId}/cancel")
    public ResponseEntity<ApiResponse<Object>> cancel(
            @PathVariable @Size(max = 32) String operationId,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody CancelOperationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                operationApplicationFacade.cancel(
                        operationId,
                        idempotencyKey,
                        request.expectedVersion(),
                        request.reasonCode())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用操作应用层查询当前用户拥有的 Operation 状态。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param operationId 操作标识
     * @return Operation 权威状态
     */
    @GetMapping("/{operationId}")
    public ResponseEntity<ApiResponse<Object>> operation(
            @PathVariable @Size(max = 32) String operationId) {
        return ResponseEntity.ok(ApiResponse.success(
                operationApplicationFacade.operation(operationId)));
    }

    /**
     * 一次性确认挑战签发请求。
     *
     * @param previewVersion 用户当前看到的预览版本
     * @param expectedVersion 操作记录的期望版本
     */
    public record ConfirmationChallengeRequest(
            @NotNull @Min(1) Integer previewVersion,
            @NotNull @Min(0) Long expectedVersion) {
    }

    /**
     * 高风险操作确认请求。
     *
     * @param previewVersion 用户明确确认的预览版本
     * @param expectedVersion 操作记录的期望版本
     * @param confirmationToken 一次性确认令牌；不得写入日志
     */
    public record ConfirmationRequest(
            @NotNull @Min(1) Integer previewVersion,
            @NotNull @Min(0) Long expectedVersion,
            @NotBlank @Size(max = 2048) String confirmationToken) {
    }

    /**
     * 操作取消请求。
     *
     * @param expectedVersion 操作记录的期望版本
     * @param reasonCode 结构化取消原因代码
     */
    public record CancelOperationRequest(
            @NotNull @Min(0) Long expectedVersion,
            @NotBlank @Size(max = 64) String reasonCode) {
    }
}
