package com.shoppilot.aftersales.controller;

import com.shoppilot.aftersales.application.AfterSalesApplicationFacade;
import com.shoppilot.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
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
 * 售后资格、预览和申请查询 HTTP 入口。
 *
 * <p>Controller 只校验请求形态；订单归属、政策版本、退款金额和重复申请必须由应用及领域层重新校验。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
@RequestMapping("/api/v1/after-sales")
public class AfterSalesController {

    private final AfterSalesApplicationFacade afterSalesApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入售后应用 Facade，建立售后 Controller 到应用层的单向调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public AfterSalesController(AfterSalesApplicationFacade afterSalesApplicationFacade) {
        this.afterSalesApplicationFacade = afterSalesApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用售后应用层执行不改变业务状态的资格检查。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param request 售后资格请求
     * @return 资格与政策计算结果
     */
    @PostMapping("/eligibility-checks")
    public ResponseEntity<ApiResponse<Object>> checkEligibility(
            @Valid @RequestBody EligibilityRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                afterSalesApplicationFacade.checkEligibility(
                        request.orderNo(),
                        request.orderItemNo(),
                        request.type(),
                        request.quantity(),
                        request.reasonCode())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用售后应用层创建版本化售后操作预览。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param request 售后预览请求
     * @return 新建的操作预览
     */
    @PostMapping("/previews")
    public ResponseEntity<ApiResponse<Object>> createPreview(
            @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
            @Valid @RequestBody PreviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(afterSalesApplicationFacade.createPreview(
                        idempotencyKey,
                        request.orderNo(),
                        request.orderItemNo(),
                        request.type(),
                        request.quantity(),
                        request.reasonCode(),
                        request.calculationRef())));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用售后应用层查询当前用户的售后申请分页。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 售后状态
     * @param type 售后类型
     * @param orderNo 外部订单号
     * @param createdFrom 创建起始日期
     * @param createdTo 创建结束日期
     * @param pageSize 分页大小
     * @param cursor 不透明游标
     * @return 售后申请分页
     */
    @GetMapping("/requests")
    public ResponseEntity<ApiResponse<Object>> requests(
            @RequestParam(required = false) @Size(max = 32) String status,
            @RequestParam(required = false) @Size(max = 32) String type,
            @RequestParam(required = false) @Size(max = 32) String orderNo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate createdTo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(afterSalesApplicationFacade.requests(
                status, type, orderNo, createdFrom, createdTo, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用售后应用层按资源归属查询售后申请详情。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param afterSalesNo 外部售后号
     * @return 售后申请详情
     */
    @GetMapping("/requests/{afterSalesNo}")
    public ResponseEntity<ApiResponse<Object>> request(
            @PathVariable @Size(max = 32) String afterSalesNo) {
        return ResponseEntity.ok(ApiResponse.success(
                afterSalesApplicationFacade.request(afterSalesNo)));
    }

    /**
     * 售后资格检查请求，不产生业务状态变更。
     *
     * @param orderNo 外部订单号
     * @param orderItemNo 外部订单项号
     * @param type 售后类型代码
     * @param quantity 申请数量
     * @param reasonCode 售后原因代码
     */
    public record EligibilityRequest(
            @NotBlank @Size(max = 32) String orderNo,
            @NotBlank @Size(max = 32) String orderItemNo,
            @NotBlank @Size(max = 32) String type,
            @NotNull @Min(1) Integer quantity,
            @NotBlank @Size(max = 64) String reasonCode) {
    }

    /**
     * 售后操作预览请求；生成预览不等于提交售后申请。
     *
     * @param orderNo 外部订单号
     * @param orderItemNo 外部订单项号
     * @param type 售后类型代码
     * @param quantity 申请数量
     * @param reasonCode 售后原因代码
     * @param calculationRef 资格或金额计算引用，用于绑定本次预览
     */
    public record PreviewRequest(
            @NotBlank @Size(max = 32) String orderNo,
            @NotBlank @Size(max = 32) String orderItemNo,
            @NotBlank @Size(max = 32) String type,
            @NotNull @Min(1) Integer quantity,
            @NotBlank @Size(max = 64) String reasonCode,
            @Size(max = 128) String calculationRef) {
    }
}
