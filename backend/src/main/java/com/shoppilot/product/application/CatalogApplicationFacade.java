package com.shoppilot.product.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 商品目录及枚举元数据查询的应用层占位门面。
 *
 * <p>该门面只定义只读查询边界，不承担订单、库存或售后资格判断。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class CatalogApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接售后元数据查询，等待字典和可用性规则实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 售后元数据
     */
    public Object afterSalesMetadata() {
        throw notImplemented("metadata.after-sales");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接工单元数据查询，等待工单字典实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @return 工单元数据
     */
    public Object ticketMetadata() {
        throw notImplemented("metadata.tickets");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接商品分页查询，等待商品仓储调用实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param categoryCode 类目代码
     * @param pageSize 分页大小
     * @param cursor 不透明游标
     * @return 商品分页结果
     */
    public Object products(String categoryCode, int pageSize, String cursor) {
        throw notImplemented("product.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接商品详情查询，等待商品仓储调用实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param productNo 外部商品号
     * @return 商品详情
     */
    public Object product(String productNo) {
        throw notImplemented("product.detail");
    }
}
