package com.shoppilot.agent.application;

import com.shoppilot.common.application.PlannedFeatureFacade;
import org.springframework.stereotype.Service;

/**
 * Agent 会话、消息和运行状态接口的应用层占位门面。
 *
 * <p>本门面只定义 HTTP 层的下游边界；后续模型调用不得绕过业务工具、用户确认、人工审批和持久化状态机。</p>
 *
 * <p>工作留痕：worklogs/2026-07-19_1642_review-controller-comments.md</p>
 *
 * @author Codex
 * @since 2026-07-19
 */
@Service
public class AgentApplicationFacade extends PlannedFeatureFacade {

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接 Agent 会话创建，等待认证归属和持久化逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param idempotencyKey 幂等键
     * @param channel 会话来源渠道
     * @return 新建且归属于当前认证用户的会话
     */
    public Object createSession(String idempotencyKey, String channel) {
        throw notImplemented("agent.session.create");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接 Agent 消息提交，等待消息与 Run 原子创建及异步调度实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param sessionId 会话标识
     * @param idempotencyKey 幂等键
     * @param content 用户消息正文；进入日志前必须脱敏
     * @return 已持久化的消息及异步 Run 标识
     */
    public Object sendMessage(String sessionId, String idempotencyKey, String content) {
        throw notImplemented("agent.message.create");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接 Agent 消息分页查询，等待会话归属和脱敏逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param sessionId 会话标识
     * @param pageSize 单页数量上限
     * @param cursor 不透明分页游标
     * @return 当前用户可见且已脱敏的消息分页
     */
    public Object messages(String sessionId, int pageSize, String cursor) {
        throw notImplemented("agent.message.list");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接 Agent Run 查询，等待状态、可见步骤和待操作聚合实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param runId Agent 运行标识
     * @return 当前用户可见的运行状态、步骤摘要和待处理动作
     */
    public Object run(String runId) {
        throw notImplemented("agent.run.detail");
    }

    /**
     * 作者：Codex
     * 创建日期：2026-07-19
     * 修改日期：2026-07-19
     * 方法作用：承接 Agent Run 取消，等待归属、版本和允许动作逻辑实现。
     * 工作留痕：worklogs/2026-07-19_1532_api-controller-scaffold.md
     *
     * @param runId Agent 运行标识
     * @param idempotencyKey 幂等键
     * @param expectedVersion Run 记录的期望版本
     * @return 取消后的运行状态
     */
    public Object cancelRun(String runId, String idempotencyKey, long expectedVersion) {
        throw notImplemented("agent.run.cancel");
    }
}
