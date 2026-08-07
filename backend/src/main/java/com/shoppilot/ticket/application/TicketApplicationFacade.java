package com.shoppilot.ticket.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * 客服工单预览与查询接口的应用层占位门面。
 *
 * <p>创建预览不等于创建工单；后续写入必须经过用户确认、归属校验和重复工单检查。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class TicketApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接工单预览创建，等待订单归属、重复工单和确认逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param type 工单类型代码
     * @param orderNo 关联外部订单号
     * @param subject 工单主题
     * @param description 问题描述
     * @return 待用户确认的工单操作预览
     */
    public Object createPreview(
            String idempotencyKey,
            String type,
            String orderNo,
            String subject,
            String description) {
        throw notImplemented("ticket.preview.create");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接当前用户工单分页查询，等待归属过滤和游标逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 工单状态筛选条件
     * @param type 工单类型筛选条件
     * @param orderNo 外部订单号筛选条件
     * @param pageSize 单页数量上限
     * @param cursor 不透明分页游标
     * @return 当前用户可见的工单分页
     */
    public Object tickets(
            String status,
            String type,
            String orderNo,
            int pageSize,
            String cursor) {
        throw notImplemented("ticket.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接工单详情查询，等待归属和可见事件过滤逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param ticketNo 外部工单号
     * @return 当前用户可见的工单详情
     */
    public Object ticket(String ticketNo) {
        throw notImplemented("ticket.detail");
    }
}
