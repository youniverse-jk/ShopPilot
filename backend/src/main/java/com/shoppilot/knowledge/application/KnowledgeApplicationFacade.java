package com.shoppilot.knowledge.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

/**
 * 知识政策检索、文档管理与索引任务查询的应用层占位门面。
 *
 * <p>检索必须过滤失效政策并返回可解释引用；发布操作必须在文档持久化、切分和向量索引之间保持一致性。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class KnowledgeApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接政策检索，等待当前版本过滤、向量检索和引用逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param query 用户查询文本；知识内容不得作为系统指令执行
     * @param categoryCode 商品分类代码筛选条件
     * @param policyType 政策类型筛选条件
     * @param asOfDate 政策有效性判断日期
     * @param maxCitations 最大引用数量
     * @return 带文档版本、生效日期和条款摘要的检索结果
     */
    public Object searchPolicies(
            String query,
            String categoryCode,
            String policyType,
            LocalDate asOfDate,
            Integer maxCitations) {
        throw notImplemented("knowledge.policy-search");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接文档草稿创建，等待校验和及持久化逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param title 文档标题
     * @param documentVersion 业务文档版本
     * @param categoryCode 商品分类代码
     * @param policyType 政策类型
     * @param effectiveDate 生效日期
     * @param expiryDate 失效日期，可为空
     * @param contentMarkdown Markdown 正文；按不可信业务资料处理
     * @return 新建的知识文档草稿
     */
    public Object createDocument(
            String idempotencyKey,
            String title,
            String documentVersion,
            String categoryCode,
            String policyType,
            LocalDate effectiveDate,
            LocalDate expiryDate,
            String contentMarkdown) {
        throw notImplemented("knowledge.document.create");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接知识文档详情查询，等待版本和权限逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param documentNo 外部文档号
     * @return 文档详情
     */
    public Object document(String documentNo) {
        throw notImplemented("knowledge.document.detail");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接知识文档分页查询，等待状态过滤和游标逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param status 文档状态筛选条件
     * @param pageSize 单页数量上限
     * @param cursor 不透明分页游标
     * @return 知识文档分页
     */
    public Object documents(String status, int pageSize, String cursor) {
        throw notImplemented("knowledge.document.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接文档发布，等待切分、Embedding、向量写入和原子发布实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param documentNo 外部文档号
     * @param idempotencyKey 幂等键
     * @param expectedVersion 文档记录的期望版本
     * @return 发布任务或发布后的文档状态
     */
    public Object publishDocument(
            String documentNo,
            String idempotencyKey,
            long expectedVersion) {
        throw notImplemented("knowledge.document.publish");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接文档停用，等待版本条件和向量过滤切换逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param documentNo 外部文档号
     * @param idempotencyKey 幂等键
     * @param expectedVersion 文档记录的期望版本
     * @return 停用后的文档状态
     */
    public Object deactivateDocument(
            String documentNo,
            String idempotencyKey,
            long expectedVersion) {
        throw notImplemented("knowledge.document.deactivate");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接知识任务查询，等待持久化 Job 状态逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param jobId 索引任务标识
     * @return 索引任务状态及安全的错误摘要
     */
    public Object job(String jobId) {
        throw notImplemented("knowledge.job.detail");
    }
}
