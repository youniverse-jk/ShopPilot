package com.shoppilot.ticket.controller;

import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.ticket.application.TicketApplicationFacade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
 * 客服工单预览和查询 HTTP 入口。
 *
 * <p>预览接口不直接创建工单；真实写入必须通过通用 Operation 确认流程。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketApplicationFacade ticketApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入工单应用 Facade，建立工单 Controller 到应用层的单向调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public TicketController(TicketApplicationFacade ticketApplicationFacade) {
        this.ticketApplicationFacade = ticketApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用工单应用层创建需要用户确认的工单预览。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param request 工单预览请求
     * @return 工单操作预览
     */
    @PostMapping("/previews")
    public ResponseEntity<ApiResponse<Object>> createPreview(
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody TicketPreviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(ticketApplicationFacade.createPreview(
                        idempotencyKey,
                        request.type(),
                        request.orderNo(),
                        request.subject(),
                        request.description())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用工单应用层查询当前用户的工单分页。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Object>> tickets(
            @RequestParam(required = false) @Size(max = 32) String status,
            @RequestParam(required = false) @Size(max = 32) String type,
            @RequestParam(required = false) @Size(max = 32) String orderNo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(
                ticketApplicationFacade.tickets(status, type, orderNo, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用工单应用层按归属查询工单详情和用户可见事件。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param ticketNo 外部工单号
     * @return 工单详情
     */
    @GetMapping("/{ticketNo}")
    public ResponseEntity<ApiResponse<Object>> ticket(
            @PathVariable @Size(max = 32) String ticketNo) {
        return ResponseEntity.ok(ApiResponse.success(ticketApplicationFacade.ticket(ticketNo)));
    }

    /**
     * 工单操作预览请求。
     *
     * @param type 工单类型代码
     * @param orderNo 关联外部订单号
     * @param subject 工单主题
     * @param description 问题描述
     */
    public record TicketPreviewRequest(
            @NotBlank @Size(max = 32) String type,
            @Size(max = 32) String orderNo,
            @NotBlank @Size(max = 120) String subject,
            @NotBlank @Size(max = 2000) String description) {
    }
}
