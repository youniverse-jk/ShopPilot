package com.shoppilot.order.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 当前用户订单及物流查询的应用层占位门面。
 *
 * <p>后续实现必须从认证上下文获取用户身份并校验订单归属，不能信任客户端或模型提供的 userId。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class OrderApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接当前用户订单分页查询，等待认证归属和仓储逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 订单状态
     * @param pageSize 分页大小
     * @param cursor 不透明游标
     * @return 订单分页结果
     */
    public Object orders(String status, int pageSize, String cursor) {
        throw notImplemented("order.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接订单详情查询，等待资源归属校验和仓储逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param orderNo 外部订单号
     * @return 订单详情
     */
    public Object order(String orderNo) {
        throw notImplemented("order.detail");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接订单物流查询，等待订单归属和物流聚合逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param orderNo 外部订单号
     * @return 多包裹物流结果
     */
    public Object logistics(String orderNo) {
        throw notImplemented("order.logistics");
    }
}
