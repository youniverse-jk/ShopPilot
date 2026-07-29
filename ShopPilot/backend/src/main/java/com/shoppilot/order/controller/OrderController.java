package com.shoppilot.order.controller;

import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.order.application.OrderApplicationFacade;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前认证用户的订单详情、列表和物流查询 HTTP 入口。
 *
 * <p>请求不接收 userId；资源归属必须由后续应用层根据服务端认证上下文校验。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderApplicationFacade orderApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入订单应用 Facade，建立订单和物流 Controller 到应用层的调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public OrderController(OrderApplicationFacade orderApplicationFacade) {
        this.orderApplicationFacade = orderApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用订单应用层查询当前认证用户的订单分页。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 订单状态过滤
     * @param pageSize 分页大小
     * @param cursor 不透明游标
     * @return 当前用户订单分页
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Object>> orders(
            @RequestParam(required = false) @Size(max = 32) String status,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(
                orderApplicationFacade.orders(status, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用订单应用层按归属查询订单详情。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param orderNo 外部订单号
     * @return 订单详情
     */
    @GetMapping("/{orderNo}")
    public ResponseEntity<ApiResponse<Object>> order(
            @PathVariable @Size(max = 32) String orderNo) {
        return ResponseEntity.ok(ApiResponse.success(orderApplicationFacade.order(orderNo)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用物流应用边界查询指定订单的多包裹物流信息。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param orderNo 外部订单号
     * @return 订单物流聚合结果
     */
    @GetMapping("/{orderNo}/logistics")
    public ResponseEntity<ApiResponse<Object>> logistics(
            @PathVariable @Size(max = 32) String orderNo) {
        return ResponseEntity.ok(ApiResponse.success(orderApplicationFacade.logistics(orderNo)));
    }
}
