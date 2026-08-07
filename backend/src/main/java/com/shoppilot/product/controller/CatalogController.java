package com.shoppilot.product.controller;

import com.shoppilot.common.api.ApiResponse;
import com.shoppilot.product.application.CatalogApplicationFacade;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品目录及前端枚举元数据的只读 HTTP 入口。
 *
 * <p>本类只转发经过约束的查询条件，不承担库存、订单或售后状态判断。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Validated
@RestController
public class CatalogController {

    private final CatalogApplicationFacade catalogApplicationFacade;

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：注入目录应用 Facade，建立元数据和商品 Controller 到应用层的调用关系。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     */
    public CatalogController(CatalogApplicationFacade catalogApplicationFacade) {
        this.catalogApplicationFacade = catalogApplicationFacade;
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用目录应用层查询售后类型和原因码元数据。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 售后元数据
     */
    @GetMapping("/api/v1/metadata/after-sales")
    public ResponseEntity<ApiResponse<Object>> afterSalesMetadata() {
        return ResponseEntity.ok(ApiResponse.success(catalogApplicationFacade.afterSalesMetadata()));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用目录应用层查询工单类型元数据。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 工单元数据
     */
    @GetMapping("/api/v1/metadata/tickets")
    public ResponseEntity<ApiResponse<Object>> ticketMetadata() {
        return ResponseEntity.ok(ApiResponse.success(catalogApplicationFacade.ticketMetadata()));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：按类目和游标调用商品应用层查询商品列表。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param categoryCode 类目代码
     * @param pageSize 分页大小
     * @param cursor 不透明游标
     * @return 商品分页结果
     */
    @GetMapping("/api/v1/products")
    public ResponseEntity<ApiResponse<Object>> products(
            @RequestParam(required = false) @Size(max = 32) String categoryCode,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @RequestParam(required = false) @Size(max = 1024) String cursor) {
        return ResponseEntity.ok(ApiResponse.success(
                catalogApplicationFacade.products(categoryCode, pageSize, cursor)));
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：调用商品应用层查询指定外部商品号的详情。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param productNo 外部商品号
     * @return 商品详情
     */
    @GetMapping("/api/v1/products/{productNo}")
    public ResponseEntity<ApiResponse<Object>> product(
            @PathVariable @Size(max = 32) String productNo) {
        return ResponseEntity.ok(ApiResponse.success(catalogApplicationFacade.product(productNo)));
    }
}
