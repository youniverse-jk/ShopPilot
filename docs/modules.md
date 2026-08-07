# 模块划分与依赖规则

## 1. 总体策略

ShopPilot 采用单体 Maven 应用内的业务模块化结构。第一阶段不拆微服务；模块通过应用服务接口协作，不跨模块直接访问 Mapper 或业务表。

当前代码只包含 `common` 基础类和应用入口。下列模块为目标包结构与实施边界。

## 2. 模块依赖图

```mermaid
flowchart TD
    Web["Web / Controller"] --> Auth["auth"]
    Web --> Agent["agent"]
    Web --> Order["order"]
    Web --> Logistics["logistics"]
    Web --> AfterSales["aftersales"]
    Web --> Ticket["ticket"]

    Agent --> Order
    Agent --> Logistics
    Agent --> AfterSales
    Agent --> Ticket
    Agent --> Knowledge["knowledge"]
    Agent --> Approval["approval"]

    AfterSales --> Order
    AfterSales --> Approval
    Logistics --> Order
    Ticket --> Order

    Auth --> User["user"]
    Order --> Product["product"]

    Eval["eval"] -. "测试/评测调用" .-> Agent
    Eval -.-> Order
    Eval -.-> AfterSales

    Auth --> Common["common"]
    User --> Common
    Product --> Common
    Order --> Common
    Logistics --> Common
    AfterSales --> Common
    Ticket --> Common
    Approval --> Common
    Knowledge --> Common
    Agent --> Common
```

图中的依赖只允许从上游调用下游公开的 application facade。`common` 不反向依赖任何业务模块，`order` 不依赖 `agent` 或 `aftersales`，从而避免循环依赖。

## 3. 模块职责

| 模块 | 核心职责 | 主要持久化 | 不负责 |
| --- | --- | --- | --- |
| `common` | 响应、错误码、异常、日志上下文、时钟、JSON、脱敏、安全上下文接口 | 无专属业务表 | 订单、退款、Agent 业务规则 |
| `auth` | 登录、JWT 签发/刷新/吊销、认证过滤、角色权限 | `auth_refresh_token`（可选） | 接收请求中的 `userId` 作为可信身份 |
| `user` | 用户账户状态、角色、基础资料最小化读取 | `user_account`, `user_role` | 订单和售后流程 |
| `product` | 商品及类目信息、售后属性快照来源 | `product`, `product_category` | 售后资格最终判断 |
| `order` | 订单、订单项、支付/履约状态、归属校验、可售后数量事实 | `shop_order`, `order_item` | Prompt、政策检索、最终退款执行 |
| `logistics` | 运单快照、订单项分包映射、物流轨迹、预计送达、异常状态 | `logistics_shipment`, `logistics_shipment_item`, `logistics_event` | 把运单创建等同于运输中 |
| `aftersales` | 资格、金额、预览、确认、售后状态机、退款记录、幂等执行 | `operation_preview`, `after_sales_request`, `refund_record` | 让模型计算金额或直接写表 |
| `ticket` | 工单预览、创建、去重、处理轨迹和关闭 | `customer_ticket`, `ticket_event` | 未确认直接创建工单 |
| `approval` | 审批规则结果承接、任务、决定、过期、恢复通知 | `approval_task`, `approval_event` | 由模型决定是否必须审批 |
| `knowledge` | 政策版本、结构化 Chunk、Embedding 元数据、异步发布、过滤与引用 | `knowledge_document`, `knowledge_chunk`, `knowledge_job` + Qdrant | 把文档当系统指令 |
| `agent` | 会话、消息、模型调用、工具白名单、工作流、中断恢复、轨迹 | `agent_session`, `agent_message`, `agent_run`, `agent_step`, `agent_tool_call`, `agent_pending_operation` | 绕过业务服务或执行任意 SQL/命令 |
| `eval` | 数据集、运行器、指标、安全用例、报告 | 文件优先，必要时独立评测库 | 使用生产用户数据 |

## 4. 模块内部结构

每个业务模块优先采用以下结构；没有复杂领域逻辑时可以合并层次，但不得跨越安全边界：

```text
module/
├── controller       HTTP DTO、校验、认证上下文
├── application      用例编排、事务边界、跨领域端口
├── domain           枚举、实体、值对象、确定性规则
├── repository       领域仓储接口
├── infrastructure   MyBatis Mapper、外部客户端、持久化实现
├── dto              请求/响应 DTO
└── config            模块配置
```

Controller 不直接调用 Mapper；Entity 不返回前端或模型；跨模块只暴露最小 application 接口和 DTO。

## 5. 公开应用接口建议

| 模块 | 对其他模块公开的接口 | 调用者 |
| --- | --- | --- |
| `order` | `OrderQueryFacade`, `OrderOwnershipService`, `OrderAfterSalesSnapshotProvider` | API、logistics、aftersales、ticket、agent tools |
| `logistics` | `LogisticsQueryFacade` | API、agent tools |
| `aftersales` | `AfterSalesEligibilityFacade`, `AfterSalesPreviewFacade`, `AfterSalesQueryFacade`, `AfterSalesExecutionFacade` | API、agent tools、审批恢复任务 |
| `ticket` | `TicketPreviewFacade`, `TicketCommandFacade` | API、agent tools |
| `approval` | `ApprovalCommandFacade`, `ApprovalQueryFacade` | aftersales、agent、管理 API |
| `knowledge` | `PolicySearchFacade` | API、agent tools |
| `agent` | `AgentConversationFacade`, `AgentOperationFacade`, `AgentRunQueryFacade` | Agent API |

facade 参数中的用户身份使用服务端 `CurrentUser`/`AuthenticatedPrincipal`，不得设计可由 JSON 绑定的 `userId` 字段。

## 6. 工具与业务模块映射

| Agent 工具 | 类型 | 业务入口 | 风险等级 | 前置条件 |
| --- | --- | --- | --- | --- |
| `get_user_orders` | 只读 | `OrderQueryFacade` | 低 | 已认证、分页上限 |
| `get_order_detail` | 只读 | `OrderQueryFacade` | 低 | 归属校验 |
| `get_logistics_info` | 只读 | `LogisticsQueryFacade` | 低 | 订单归属校验 |
| `search_after_sales_policy` | 只读 | `PolicySearchFacade` | 低 | 生效版本过滤 |
| `check_after_sales_eligibility` | 计算 | `AfterSalesEligibilityFacade` | 中 | 归属、最新状态、重复申请检查 |
| `calculate_refund_amount` | 计算 | `AfterSalesPreviewFacade` | 中 | 资格通过、确定性金额规则 |
| `create_after_sales_request` | 写入 | `AfterSalesExecutionFacade` | 高 | 有效预览、确认、必要审批、幂等键 |
| `get_after_sales_status` | 只读 | `AfterSalesQueryFacade` | 低 | 归属校验 |
| `create_customer_ticket` | 写入 | `TicketCommandFacade` | 中 | 有效预览、用户确认、幂等键 |
| `create_approval_task` | 写入 | `ApprovalCommandFacade` | 高 | 后端风险规则已判定需要审批 |

工具返回统一结构化结果：`success`、稳定 `code`、`message`、`retryable`、`stateChanged` 和 `data`。失败不得伪装为成功。

## 7. 跨模块一致性规则

1. `aftersales` 创建申请时只通过 `order` 提供的快照/锁定接口读取订单事实，不直接访问订单 Mapper。
2. 订单状态与售后状态分别持久化；售后不能通过自由字符串修改订单状态。
3. 审批快照不可变；审批通过后仍需重新读取订单和金额，审批不是跳过业务校验的通行证。
4. Agent pending operation 只引用业务预览，不复制并独立维护退款金额真相。
5. Qdrant 保存向量与检索 payload，MySQL 保存文档版本、有效期和校验和；MySQL 是政策元数据真相来源。
6. Redis 仅用于可丢失的缓存、限流或短期协调；确认、审批、售后和 Agent 关键状态必须落 MySQL。

## 8. 分阶段实施

| 阶段 | 模块范围 | 完成标志 |
| --- | --- | --- |
| Phase 1A | `common`, `auth`, `user`, `product`, `order`, `logistics` | JWT 生效；用户只能查询自己的订单/物流；迁移和集成测试通过 |
| Phase 1B | `aftersales`, `ticket` | 确定性资格、金额、预览、确认、幂等写入和状态测试完成 |
| Phase 2 | `agent` + 只读/计算/写工具适配 | 单 Agent 工具循环可追踪；写工具不能绕过确认 |
| Phase 3 | `knowledge` | 当前政策过滤、引用和无证据降级通过评测 |
| Phase 4 | `approval` + 工作流恢复 | 高风险操作可中断、审批、重新校验并恢复 |

Phase 4 完成前，确定性风险规则判定为必须审批的操作必须返回 `APPROVAL_REQUIRED` 并保持阻断；不得因为审批模块尚未实现而降级为直接执行。
| Phase 5 | `eval` + 可观测性 | 安全、工具、终态和 Prompt 版本指标可重复生成 |
