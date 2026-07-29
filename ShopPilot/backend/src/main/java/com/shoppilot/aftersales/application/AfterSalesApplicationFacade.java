package com.shoppilot.aftersales.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

/**
 * 售后资格、预览与查询接口的应用层占位门面。
 *
 * <p>金额、归属、状态、政策版本和重复申请校验必须由后续确定性业务服务完成，本类不得根据 Controller
 * 入参直接判定退款资格或金额。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class AfterSalesApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接售后资格检查，等待归属、状态、政策和数量规则实现。
     * 工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md
     *
     * @param orderNo 外部订单号
     * @param orderItemNo 外部订单项号
     * @param type 售后类型代码
     * @param quantity 申请数量
     * @param reasonCode 售后原因代码
     * @return 资格检查结果
     */
    public Object checkEligibility(
            String orderNo,
            String orderItemNo,
            String type,
            int quantity,
            String reasonCode) {
        throw notImplemented("after-sales.eligibility");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接售后预览创建，等待金额计算和确认令牌逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md
     *
     * @param idempotencyKey 幂等键
     * @param orderNo 外部订单号
     * @param orderItemNo 外部订单项号
     * @param type 售后类型代码
     * @param quantity 申请数量
     * @param reasonCode 售后原因代码
     * @param calculationRef 资格检查或金额计算引用，用于防止预览与计算结果错配
     * @return 操作预览
     */
    public Object createPreview(
            String idempotencyKey,
            String orderNo,
            String orderItemNo,
            String type,
            int quantity,
            String reasonCode,
            String calculationRef) {
        throw notImplemented("after-sales.preview.create");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接售后申请分页查询，等待归属过滤和游标实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 售后状态筛选条件
     * @param type 售后类型筛选条件
     * @param orderNo 外部订单号筛选条件
     * @param createdFrom 创建日期起点（含）
     * @param createdTo 创建日期终点（含）
     * @param pageSize 单页数量上限
     * @param cursor 不透明分页游标
     * @return 售后申请分页
     */
    public Object requests(
            String status,
            String type,
            String orderNo,
            LocalDate createdFrom,
            LocalDate createdTo,
            int pageSize,
            String cursor) {
        throw notImplemented("after-sales.request.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接售后申请详情查询，等待资源归属和时间线聚合实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param afterSalesNo 外部售后号
     * @return 售后申请详情
     */
    public Object request(String afterSalesNo) {
        throw notImplemented("after-sales.request.detail");
    }
}
