package com.shoppilot.agent.controller;

import com.shoppilot.agent.application.AgentApplicationFacade;
import com.shoppilot.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Agent 会话、消息和 Run 状态的 HTTP 入口。
 *
 * <p>本类不直接调用模型或业务数据库；所有写操作经应用层进入可追踪、可恢复的工作流。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/agent")
public class AgentController {

    private final AgentApplicationFacade agentApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入 Agent 应用 Facade，建立会话、消息和 Run Controller 到应用层的调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public AgentController(AgentApplicationFacade agentApplicationFacade) {
        this.agentApplicationFacade = agentApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用 Agent 应用层为当前认证用户创建会话。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<Object>> createSession(
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody CreateSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        agentApplicationFacade.createSession(idempotencyKey, request.channel())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用 Agent 应用层持久化用户消息并异步创建一次 Run。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<ApiResponse<Object>> sendMessage(
            @PathVariable @Size(max = 32) String sessionId,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(
                        agentApplicationFacade.sendMessage(
                                sessionId, idempotencyKey, request.content())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用 Agent 应用层按归属查询会话消息分页。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<ApiResponse<Object>> messages(
            @PathVariable @Size(max = 32) String sessionId,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(
                agentApplicationFacade.messages(sessionId, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用 Agent 应用层按归属查询 Run 权威状态和用户可见步骤。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping("/runs/{runId}")
    public ResponseEntity<ApiResponse<Object>> run(
            @PathVariable @Size(max = 32) String runId) {
        return ResponseEntity.ok(ApiResponse.success(agentApplicationFacade.run(runId)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用 Agent 应用层按版本和允许动作取消 Run，不回滚已成功业务操作。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @PostMapping("/runs/{runId}/cancel")
    public ResponseEntity<ApiResponse<Object>> cancelRun(
            @PathVariable @Size(max = 32) String runId,
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody VersionCommandRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                agentApplicationFacade.cancelRun(
                        runId, idempotencyKey, request.expectedVersion())));
    }

    /**
     * Agent 会话创建请求。
     *
     * @param channel 会话来源渠道
     */
    public record CreateSessionRequest(@NotBlank @Size(max = 32) String channel) {
    }

    /**
     * Agent 消息提交请求。
     *
     * @param content 用户消息正文；进入日志或轨迹前必须脱敏
     */
    public record SendMessageRequest(@NotBlank @Size(max = 4000) String content) {
    }

    /**
     * Agent Run 状态变更的乐观锁请求。
     *
     * @param expectedVersion Run 记录的期望版本
     */
    public record VersionCommandRequest(@NotNull @Min(0) Long expectedVersion) {
    }
}
