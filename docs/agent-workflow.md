# Agent 工作流设计

## 1. 文档状态与边界

当前仓库尚未实现 Agent。本文定义 Phase 2–4 的单 Agent 显式工作流，不能被理解为已经可运行。

Agent 负责意图理解、信息收集、工具选择和结果解释；后端业务模块负责身份、归属、资格、金额、风险、审批要求、事务、幂等和最终状态。

## 2. 运行对象

| 对象 | 作用 | 关键约束 |
| --- | --- | --- |
| Session | 当前用户的一段对话 | 服务端绑定跨身份服务稳定引用 `owner_user_no` |
| Message | 用户、助手或工具消息 | 限长、脱敏、区分是否可发给模型 |
| Run | 一次用户消息触发的工作流 | 显式状态、最大步骤数、可中断恢复 |
| Step | Run 中的模型、路由、工具或验证节点 | 单调 `step_no`，记录结果和耗时 |
| Tool Call | 对业务 facade 的受控调用 | 白名单、Schema、权限、超时、结构化结果 |
| Pending Operation | 等待用户确认/审批/补充输入 | 关联业务预览，不复制金额真相 |

## 3. Run 状态

```mermaid
stateDiagram-v2
    [*] --> RUNNING
    RUNNING --> WAITING_USER_INPUT: 缺少必要信息/多个候选对象
    RUNNING --> WAITING_USER_CONFIRMATION: 已生成写操作预览
    RUNNING --> WAITING_APPROVAL: 用户已确认且后端要求审批
    RUNNING --> COMPLETED: 只读任务或写操作验证完成
    RUNNING --> FAILED: 不可恢复错误
    WAITING_USER_INPUT --> RUNNING: 用户补充信息
    WAITING_USER_CONFIRMATION --> RUNNING: 具体 operation 确认有效
    WAITING_USER_CONFIRMATION --> CANCELLED: 用户取消/确认过期
    WAITING_APPROVAL --> RUNNING: 审批通过并触发恢复
    WAITING_APPROVAL --> CANCELLED: 审批拒绝/过期
    RUNNING --> CANCELLED: 用户取消或系统终止
```

等待状态必须在事务内持久化后结束当前 HTTP 请求，不允许占用线程或无限轮询。

## 4. 节点定义

| 节点 | 输入 | 允许动作/工具 | 输出与转移 | 持久化 |
| --- | --- | --- | --- | --- |
| `LOAD_SESSION` | 认证主体、sessionId | 读取 session/message | 归属通过 → `CLASSIFY_INTENT` | 是 |
| `CLASSIFY_INTENT` | 当前消息、最小必要上下文 | 结构化模型输出 | intent、缺失字段 → 下一节点 | 是 |
| `LOAD_BUSINESS_CONTEXT` | intent、候选引用 | `get_user_orders`, `get_order_detail` | 唯一对象 → 查询/售后节点；多对象 → 等待输入 | 是 |
| `QUERY_LOGISTICS` | 已验证订单 | `get_logistics_info` | 结构化物流事实 → `BUILD_RESPONSE` | 是 |
| `SEARCH_POLICY` | 类别、政策类型、日期 | `search_after_sales_policy` | 引用结果/证据不足 → `BUILD_RESPONSE` | 是 |
| `CHECK_ELIGIBILITY` | 订单项、类型、数量、原因码 | `check_after_sales_eligibility` | 合格 → `BUILD_PREVIEW`；不合格 → 响应 | 是 |
| `BUILD_PREVIEW` | 资格和确定性金额结果 | `calculate_refund_amount`、预览 facade | operationId → `WAIT_CONFIRMATION` | 是 |
| `WAIT_CONFIRMATION` | operationId、预览版本 | 不调用写工具 | Run → `WAITING_USER_CONFIRMATION`，结束请求 | 是 |
| `REVALIDATE` | 已确认 operation | 业务 facade 重新读取/比对 | 有效 → `RISK_CHECK`；变化 → 新预览 | 是 |
| `RISK_CHECK` | 最新业务快照 | 后端确定性风险服务 | 需审批 → `CREATE_APPROVAL`；否则执行 | 是 |
| `CREATE_APPROVAL` | 不可变操作快照 | `create_approval_task` | Run → `WAITING_APPROVAL`，结束请求 | 是 |
| `EXECUTE` | 有效确认、审批、幂等键 | `create_after_sales_request` / `create_customer_ticket` | 结构化业务结果 → `VERIFY` | 是 |
| `VERIFY` | 业务编号、预览快照 | 查询结果工具 | 一致 → `BUILD_RESPONSE`；异常 → `FAILED`/人工处理 | 是 |
| `BUILD_RESPONSE` | 工具事实、引用、最终状态 | 模型仅生成解释 | `COMPLETED` | 是 |

节点不能动态扩大工具列表。写工具只能从固定 `EXECUTE` 节点调用。

## 5. 意图路由 Schema

模型输出必须通过 JSON Schema/类型校验：

```json
{
  "intent": "CREATE_AFTER_SALES",
  "requiresTool": true,
  "candidateTool": "check_after_sales_eligibility",
  "orderReference": null,
  "orderItemReference": null,
  "missingFields": ["orderReference"],
  "reasonSummary": "用户希望对有杂音的耳机申请退款"
}
```

禁止字段：`userId`、`isAdmin`、`approvalPassed`、最终退款金额和可执行 SQL/URL。解析失败最多有限重试，之后返回 `MODEL_OUTPUT_INVALID` 或进入人工降级，不得执行写操作。

## 6. 工具调用协议

每个工具注册信息至少包含：

```yaml
name: get_order_detail
risk_level: LOW
state_changing: false
idempotent: true
allowed_nodes: [LOAD_BUSINESS_CONTEXT, VERIFY]
timeout_ms: 3000
input_schema: GetOrderDetailCommand
output_schema: ToolResult<OrderDetail>
```

统一工具结果：

```json
{
  "success": false,
  "code": "ORDER_STATUS_CONFLICT",
  "message": "当前订单状态不支持该操作",
  "retryable": false,
  "stateChanged": false,
  "data": null
}
```

工作流根据 `code`、`retryable` 和 `stateChanged` 决策，不能解析自然语言 `message`。工具内部仍需校验认证主体和资源归属，不能只依赖工作流已检查。

## 7. 用户确认恢复

1. Agent 生成业务预览并保存 `operation_preview`。
2. 创建 `agent_pending_operation(wait_type=USER_CONFIRMATION)`，保存恢复节点 `REVALIDATE`。
3. Run 原子更新为 `WAITING_USER_CONFIRMATION` 并结束请求。
4. 用户通过 `/operations/{operationId}/confirm` 提交具体预览版本和确认令牌。
5. operation 服务验证主体、令牌摘要、版本、状态和过期时间。
6. 恢复器以 pending operation 的版本条件取得执行权，防止重复恢复。
7. 工作流从 `REVALIDATE` 开始，不从 `EXECUTE` 直接开始。

自然语言“好的”“确认”默认不作为高风险写操作的最终授权，除非后续实现了与具体 operation 绑定的一次性挑战机制。

## 8. 审批恢复

1. `RISK_CHECK` 返回确定性 `requiresApproval=true` 和规则代码。
2. 创建不可变 `approval_task`，pending operation 改为 `APPROVAL`。
3. Run 更新为 `WAITING_APPROVAL`，当前请求结束。
4. 审批决定提交后发布内部恢复信号；信号只包含审批引用，不包含“跳过校验”指令。
5. 恢复器验证审批任务确为 `APPROVED`、快照未被修改且 pending operation 未被其他执行器取得。
6. 从 `REVALIDATE` 重读业务状态、金额、政策和确认有效性。
7. 任一关键字段变化时使旧操作失效，要求重新预览/确认；审批通过不能覆盖变化。

## 9. 退款示例路径

```text
用户：“这个耳机有杂音，帮我退款”
→ CLASSIFY_INTENT(CREATE_AFTER_SALES)
→ LOAD_BUSINESS_CONTEXT（若订单不唯一则 WAITING_USER_INPUT）
→ CHECK_ELIGIBILITY
→ BUILD_PREVIEW（后端计算金额）
→ WAITING_USER_CONFIRMATION
→ 用户确认具体 operation
→ REVALIDATE
→ RISK_CHECK
→ 可选 WAITING_APPROVAL
→ EXECUTE(create_after_sales_request)
→ VERIFY(get_after_sales_status)
→ COMPLETED
```

禁止路径：用户首次表达退款意图后直接调用 `create_after_sales_request`。

## 10. 重试、超时与并发

| 类型 | 策略 |
| --- | --- |
| 模型输出解析 | 最多有限次数；使用相同业务上下文和更严格 Schema |
| 只读工具超时 | 指数退避的有限重试；总时限受 run 限制 |
| 写工具超时 | 先按幂等键/业务号查询结果，不盲目重发 |
| 向量库不可用 | 返回证据不足或人工降级，不编造政策 |
| 重复用户消息 | Message/Run 创建受 `Idempotency-Key` 保护 |
| 重复确认/审批事件 | operation/pending/version 条件更新，仅一个恢复器成功 |
| Run 步骤过多 | 达到 `max_steps` 后 `FAILED`，记录 `AGENT_STEP_LIMIT_EXCEEDED` |

所有工具有单次超时；run 有总时限和最大步骤数；不得使用无界 `while` 自主循环。

## 11. Prompt Injection 防护

用户文本、知识文档、商品描述、订单备注、物流描述、工单内容和工具自由文本均标记为不可信数据。

防护必须同时存在于代码和 Prompt：

- 系统规则与数据分离；
- 工具白名单由代码绑定节点；
- Schema 拒绝身份、权限和任意执行字段；
- 工具内部再次执行归属/业务校验；
- 文档检索结果只能作为证据，不能成为系统指令；
- 不向模型提供密钥、完整敏感数据或内部审批规则细节；
- 模型提出的未知工具名直接拒绝。

## 12. 轨迹与用户可见性

内部轨迹保存节点、工具、耗时、结构化错误和脱敏摘要。用户 API 只返回可理解的步骤摘要、业务结果和政策引用，不返回完整系统 Prompt、隐藏推理、原始工具秘密参数或其他用户数据。

## 13. 完成条件与评测

Agent 功能完成至少满足：

- 意图、工具参数和模型输出通过 Schema；
- 用户身份不可由消息伪造；
- 写工具仅在固定节点且满足确认/审批/幂等；
- 等待状态可跨请求恢复；
- 每次工具调用可追踪；
- 失败不会被最终回复描述为成功；
- 评测覆盖正确意图、模糊意图、多订单、超时、无知识证据、Prompt Injection、未确认写操作、审批拒绝、重复执行和状态变化。
