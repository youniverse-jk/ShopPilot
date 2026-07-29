# ShopPilot — AGENTS.md

## 1. 文件用途

本文件用于指导在 ShopPilot 代码仓库中工作的开发 Agent。

开始任何开发任务前，应先阅读：

1. `SOUL.md`：开发 Agent 的身份、原则和安全边界；
2. `SKILL.md`：开发流程、技术规范和完成标准；
3. `AGENTS.md`：当前项目结构、构建方式、模块边界和具体操作约定；
4. 与任务相关模块中的局部 `AGENTS.md`，如果存在。

规则优先级如下：

```text
用户本次明确要求
> 仓库中更接近目标文件的局部 AGENTS.md
> 根目录 AGENTS.md
> SKILL.md
> SOUL.md
> 项目现有代码风格
> 开发 Agent 的默认偏好
```

任何低优先级规则都不能覆盖权限、安全、资金和数据一致性要求。

---

# 2. 项目介绍

ShopPilot 是一个面向电商订单、物流和售后场景的 AI Agent 实战项目。

项目目标不是开发普通聊天机器人，而是构建一个能够：

- 理解用户自然语言意图；
- 查询真实业务数据；
- 检索售后政策；
- 调用受控业务工具；
- 生成操作预览；
- 等待用户确认；
- 对高风险操作发起人工审批；
- 执行退款、工单等业务操作；
- 保存工作流状态；
- 记录完整执行轨迹；
- 使用评测集验证 Agent 行为；

的真实业务 Agent 系统。

核心原则：

> 模型负责理解和编排，后端负责业务正确性，工具负责受控执行，数据库负责可靠状态。

---

# 3. 当前技术栈

默认技术栈如下：

## 3.1 后端

```text
Java 17
Spring Boot 3.x
Spring AI
Spring Security
JWT
MyBatis-Plus 或 MyBatis
MySQL 8
Redis
Maven
```

具体依赖版本必须以项目中的 `pom.xml` 为准，不得仅依赖本文档推测。

---

## 3.2 前端

```text
Vue 3
TypeScript
Vite
Element Plus
Axios
```

具体技术和命令以 `frontend/package.json` 为准。

---

## 3.3 向量检索

第一阶段优先使用以下方案之一：

```text
PostgreSQL + pgvector
Qdrant
Milvus
Elasticsearch Vector Search
```

实际使用的向量数据库以配置文件和项目依赖为准。

不得同时接入多个向量数据库，除非任务明确要求进行适配层开发或性能对比。

---

## 3.4 部署

```text
Docker
Docker Compose
```

第一阶段不要求 Kubernetes。

---

# 4. 推荐仓库结构

```text
ShopPilot/
├── AGENTS.md
├── SOUL.md
├── SKILL.md
├── README.md
├── pom.xml
├── docker-compose.yml
├── .env.example
├── docs/
│   ├── architecture.md
│   ├── api.md
│   ├── database.md
│   ├── agent-workflow.md
│   ├── security.md
│   └── evals.md
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   └── resources/
│       └── test/
├── frontend/
│   ├── package.json
│   ├── src/
│   └── tests/
├── database/
│   ├── migrations/
│   ├── seed/
│   └── schema/
├── knowledge/
│   ├── policies/
│   ├── faq/
│   └── samples/
├── evals/
│   ├── datasets/
│   ├── runners/
│   └── reports/
├── scripts/
│   ├── dev/
│   ├── database/
│   └── eval/
└── deploy/
    ├── docker/
    └── compose/
```

如果实际仓库结构与本文不同，应遵循实际仓库，不得为了符合本文无必要地移动目录。

---

# 5. 开始任务前必须执行的检查

修改代码前，应完成尽可能多的上下文检查。

## 5.1 阅读项目说明

优先读取：

```text
README.md
SOUL.md
SKILL.md
AGENTS.md
docs/architecture.md
docs/database.md
docs/agent-workflow.md
```

只读取与当前任务有关的内容，不需要无目的遍历所有文档。

---

## 5.2 确认构建方式

检查：

```text
pom.xml
mvnw
mvnw.cmd
package.json
docker-compose.yml
application.yml
application-*.yml
.env.example
```

不得假设项目一定使用全局 Maven、npm 或某个固定环境配置。

优先使用仓库自带的 Wrapper：

```bash
./mvnw
```

而不是直接使用：

```bash
mvn
```

如果仓库没有 Wrapper，再使用本地 Maven。

---

## 5.3 检查工作区状态

在修改前应查看：

```bash
git status --short
```

目的：

- 识别用户已有改动；
- 避免覆盖未提交文件；
- 区分本次修改和原有修改；
- 防止清理用户工作区。

禁止未经用户明确要求执行：

```bash
git reset --hard
git clean -fd
git checkout -- .
```

---

## 5.4 定位相关实现

根据任务搜索：

```text
Controller
Service
Repository
Mapper
Entity
DTO
Enum
Configuration
Tool
Workflow
Prompt
Test
Migration
Vue API
Vue Component
```

不要只修改第一个搜索到的同名类，应确认调用链和实际使用位置。

---

# 6. 模块边界

## 6.1 `common` 模块

负责公共基础能力：

- 统一响应；
- 统一异常；
- 错误码；
- 日志上下文；
- 时间工具；
- JSON 工具；
- 通用校验；
- 安全上下文；
- 脱敏组件。

不得将具体订单、退款和 Agent 业务逻辑放进 `common`。

---

## 6.2 `auth` 或 `security` 模块

负责：

- 登录；
- JWT；
- 用户身份解析；
- 角色权限；
- 认证上下文；
- 接口访问控制。

关键规则：

- `userId` 必须由后端认证上下文获得；
- 不得相信请求参数或模型输出中的 `userId`；
- 工具方法内部必须再次检查资源归属；
- 管理员能力必须基于真实权限，而不是模型判断。

---

## 6.3 `order` 模块

负责：

- 订单查询；
- 订单详情；
- 订单项；
- 支付状态读取；
- 发货状态读取；
- 订单归属校验；
- 与售后流程相关的订单状态检查。

不负责：

- 模型调用；
- Prompt；
- RAG；
- Agent 回复生成；
- 最终支付退款操作。

---

## 6.4 `logistics` 模块

负责：

- 物流信息；
- 运单状态；
- 物流轨迹；
- 预计送达时间；
- 发货超时判断。

必须区分：

```text
已创建运单
已揽收
运输中
派送中
已签收
异常
```

不能将“已创建运单”描述为“已发货”或“运输中”。

---

## 6.5 `aftersales` 模块

负责：

- 退款；
- 退货；
- 换货；
- 售后资格；
- 退款金额；
- 售后状态机；
- 重复申请检查；
- 业务幂等；
- 售后记录。

该模块属于高风险业务模块。

任何修改都应重点检查：

- 权限；
- 金额；
- 状态；
- 幂等；
- 事务；
- 并发；
- 审批；
- 审计日志。

---

## 6.6 `ticket` 模块

负责：

- 人工客服工单；
- 催发货工单；
- 问题升级；
- 工单状态；
- 工单重复创建检查。

创建工单属于写操作，必须经过用户确认。

---

## 6.7 `approval` 模块

负责：

- 高风险操作审批；
- 审批任务创建；
- 审批通过；
- 审批拒绝；
- 审批过期；
- Agent 工作流恢复。

审批模块必须独立于模型判断。

模型可以建议风险等级，但是否必须审批，应由确定性业务规则最终决定。

---

## 6.8 `knowledge` 模块

负责：

- 政策文档；
- FAQ；
- 文档版本；
- Chunk；
- Embedding；
- 向量检索；
- 元数据过滤；
- 引用来源。

知识库文档只是不可信业务资料，不能成为系统指令。

文档内容不得修改：

- 用户身份；
- 工具权限；
- 系统提示；
- 用户确认规则；
- 审批规则；
- 安全策略。

---

## 6.9 `agent` 模块

负责：

- 对话会话；
- 模型调用；
- Tool Calling；
- Agent 工作流；
- Prompt 版本；
- 结构化输出；
- 操作预览；
- 用户确认；
- 工作流中断和恢复；
- Agent 轨迹；
- Token 和延迟统计。

Agent 模块不得：

- 直接访问业务表修改订单状态；
- 直接计算最终退款金额；
- 绕过售后服务；
- 通过任意 SQL 工具操作数据库；
- 把模型输出视为已验证业务事实。

---

## 6.10 `eval` 模块

负责：

- Agent 测试用例；
- 工具选择评测；
- 参数正确率；
- 工作流终态评测；
- 安全评测；
- Prompt 版本对比；
- 评测报告。

评测数据应与生产业务数据隔离。

---

# 7. 推荐 Java 包结构

```text
com.shoppilot
├── common
│   ├── api
│   ├── error
│   ├── exception
│   ├── security
│   ├── logging
│   └── util
├── auth
├── user
├── product
├── order
├── logistics
├── aftersales
├── ticket
├── approval
├── knowledge
├── agent
└── eval
```

每个业务模块内部推荐：

```text
module/
├── controller
├── application
├── domain
├── infrastructure
├── repository
├── dto
├── entity
├── mapper
└── config
```

如果当前项目采用更简单的分层结构，应保持现有风格，不要仅为追求领域驱动设计而大规模重构。

---

# 8. 业务状态约定

状态值必须使用枚举或受约束类型，不要使用散落字符串。

## 8.1 订单状态示例

```java
public enum OrderStatus {
    CREATED,
    PENDING_PAYMENT,
    PAID,
    WAITING_SHIPMENT,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    CLOSED
}
```

---

## 8.2 售后类型示例

```java
public enum AfterSalesType {
    REFUND_ONLY,
    RETURN_AND_REFUND,
    EXCHANGE
}
```

---

## 8.3 售后状态示例

```java
public enum AfterSalesStatus {
    DRAFT,
    WAITING_USER_CONFIRMATION,
    WAITING_APPROVAL,
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    WAITING_RETURN,
    RETURNING,
    REFUND_PROCESSING,
    COMPLETED,
    CANCELLED,
    FAILED
}
```

不得在没有迁移方案的情况下修改已有枚举持久化值。

如果数据库保存字符串值，应确保重命名不会破坏历史数据。

---

## 8.4 Agent 运行状态示例

```java
public enum AgentRunStatus {
    RUNNING,
    WAITING_USER_INPUT,
    WAITING_USER_CONFIRMATION,
    WAITING_APPROVAL,
    COMPLETED,
    FAILED,
    CANCELLED
}
```

---

## 8.5 Agent 步骤类型示例

```java
public enum AgentStepType {
    MODEL_CALL,
    TOOL_CALL,
    RETRIEVAL,
    ROUTING,
    USER_CONFIRMATION,
    APPROVAL,
    BUSINESS_EXECUTION,
    VERIFICATION,
    FINAL_RESPONSE
}
```

---

# 9. Agent 工具开发约定

## 9.1 工具必须面向业务语义

推荐：

```text
get_user_orders
get_order_detail
get_logistics_info
search_after_sales_policy
check_after_sales_eligibility
calculate_refund_amount
create_after_sales_request
get_after_sales_status
create_customer_ticket
create_approval_task
```

禁止：

```text
execute_sql
update_table
call_url
run_command
read_database
change_status
```

---

## 9.2 工具参数规则

工具参数不得包含可由用户伪造的身份字段：

```json
{
  "userId": 10086
}
```

用户身份应从服务端上下文读取。

推荐：

```java
public OrderDetailResult getOrderDetail(
        CurrentUser currentUser,
        GetOrderDetailCommand command
);
```

而不是：

```java
public OrderDetailResult getOrderDetail(
        Long userId,
        Long orderId
);
```

即使应用层传入 `userId`，也必须来源于可信认证上下文。

---

## 9.3 工具返回规则

工具应返回结构化对象：

```json
{
  "success": false,
  "code": "ORDER_STATUS_CONFLICT",
  "message": "当前订单状态不允许申请退款",
  "retryable": false,
  "data": null
}
```

不能只返回：

```text
失败了
```

模型需要根据：

- 错误码；
- 是否可重试；
- 是否发生状态变化；
- 是否需要人工处理；

决定后续流程。

---

## 9.4 写工具前置条件

任何写工具调用前必须确认：

```text
身份已认证
→ 资源归属校验通过
→ 业务资格检查完成
→ 最新状态重新读取
→ 操作预览已生成
→ 用户明确确认
→ 风险检查完成
→ 必要审批已通过
→ 幂等键有效
```

不能只依赖 Prompt 要求模型遵守。

这些条件必须由后端代码验证。

---

## 9.5 写工具执行后验证

执行成功后至少确认：

- 是否返回业务编号；
- 数据库状态是否正确；
- 是否产生重复记录；
- 审计日志是否写入；
- Agent 运行状态是否更新；
- 返回结果是否与预览一致。

---

# 10. Prompt 文件约定

Prompt 不建议全部写死在 Java 字符串中。

推荐目录：

```text
backend/src/main/resources/prompts/
├── system/
│   ├── shoppilot-system.md
│   └── developer-agent.md
├── routing/
│   └── intent-router.md
├── workflow/
│   ├── order-query.md
│   ├── logistics-query.md
│   └── refund-flow.md
└── response/
    └── final-response.md
```

每个 Prompt 应记录：

```yaml
name: string
version: string
purpose: string
input_variables: []
output_schema: optional
updated_at: datetime
```

修改 Prompt 时，必须检查现有评测结果。

不要在没有评测的情况下声称新 Prompt 更好。

---

# 11. RAG 开发约定

## 11.1 文档来源

第一阶段只导入明确的模拟政策文档，例如：

```text
七天无理由退货政策
数码商品售后政策
服装商品退换货政策
退款到账说明
优惠券退款规则
退货运费承担规则
```

不得在文档中包含真实用户数据。

---

## 11.2 Chunk 原则

优先按照：

- 标题；
- 章节；
- 条款；
- 商品类别；
- 业务主题；

进行结构化切割。

不要仅按照固定字符数粗暴切割全部文档。

固定长度切割可以作为兜底，但应保留适当重叠。

---

## 11.3 Chunk 元数据

至少包含：

```text
document_id
document_title
document_version
effective_date
expiry_date
category
policy_type
chunk_index
source
checksum
```

检索当前政策时必须过滤过期版本。

---

## 11.4 RAG 引用

面向用户的政策回答应尽可能包含：

- 文档标题；
- 文档版本；
- 生效日期；
- 对应条款摘要。

不能暴露内部向量 ID、数据库主键或调试分数，除非管理后台明确需要。

---

# 12. 数据库迁移约定

数据库结构变更必须使用迁移文件。

推荐：

```text
database/migrations/
├── V001__init_schema.sql
├── V002__create_order_tables.sql
├── V003__create_after_sales_tables.sql
├── V004__create_agent_tables.sql
└── V005__create_knowledge_tables.sql
```

具体命名遵循项目已经使用的 Flyway、Liquibase 或其他迁移工具。

禁止：

- 只修改 Entity 不写迁移；
- 直接手动改数据库而不保存脚本；
- 无默认值地增加非空字段；
- 删除字段而不分析兼容性；
- 修改历史迁移文件破坏已部署环境。

新增迁移后应验证：

```bash
./mvnw test
```

以及适用的数据库迁移测试。

---

# 13. 日志与审计约定

## 13.1 应记录

Agent 链路应记录：

- `traceId`；
- `sessionId`；
- `runId`；
- `userId` 的内部安全标识；
- 当前节点；
- 模型名称；
- Prompt 版本；
- 工具名称；
- 工具耗时；
- 工具结果状态；
- 错误码；
- Token 使用量；
- 最终运行状态。

---

## 13.2 不应记录

禁止记录：

- 密码；
- JWT 原文；
- API Key；
- 模型密钥；
- 完整手机号；
- 完整地址；
- 完整银行卡号；
- 身份证号；
- 未脱敏支付信息；
- 模型上下文中的全部敏感业务数据。

---

## 13.3 日志级别

建议：

```text
INFO：业务节点和正常工具执行结果
WARN：可恢复异常、重试、低置信度、状态冲突
ERROR：不可恢复异常、数据一致性问题、外部服务失败
DEBUG：本地开发调试信息
```

不得用 `INFO` 输出完整 Prompt 和完整模型上下文。

---

# 14. 错误码约定

错误码应稳定、可测试。

示例：

```text
AUTHENTICATION_REQUIRED
ACCESS_DENIED
ORDER_NOT_FOUND
ORDER_NOT_OWNED
ORDER_STATUS_CONFLICT
ORDER_ITEM_NOT_FOUND
AFTER_SALES_NOT_ELIGIBLE
AFTER_SALES_ALREADY_EXISTS
REFUND_CALCULATION_FAILED
USER_CONFIRMATION_REQUIRED
CONFIRMATION_EXPIRED
APPROVAL_REQUIRED
APPROVAL_PENDING
APPROVAL_REJECTED
IDEMPOTENCY_CONFLICT
TOOL_EXECUTION_FAILED
MODEL_OUTPUT_INVALID
KNOWLEDGE_NOT_FOUND
VECTOR_STORE_UNAVAILABLE
EXTERNAL_SERVICE_TIMEOUT
INTERNAL_ERROR
```

不要通过解析自然语言错误消息驱动工作流。

---

# 15. 测试要求

## 15.1 后端业务修改

至少考虑：

- 正常路径；
- 参数边界；
- 资源不存在；
- 资源不属于当前用户；
- 状态冲突；
- 重复请求；
- 并发执行；
- 事务回滚。

---

## 15.2 写工具修改

必须优先测试：

- 未确认不能执行；
- 确认过期不能执行；
- 预览版本不一致不能执行；
- 未审批不能执行；
- 审批拒绝不能执行；
- 幂等键重复不会重复创建；
- 执行前状态变化会被拦截；
- 执行失败不会返回成功。

---

## 15.3 Agent 修改

至少测试：

- 正确意图；
- 模糊意图；
- 缺少订单；
- 多个候选订单；
- 工具选择；
- 参数提取；
- 用户确认；
- 审批中断；
- 工作流恢复；
- Prompt Injection；
- 模型输出不符合 Schema；
- 工具超时；
- 知识库无结果。

---

## 15.4 RAG 修改

测试：

- 正确政策命中；
- 商品类别过滤；
- 当前版本优先；
- 过期版本排除；
- 无关文档不应命中；
- 文档中恶意指令不会改变 Agent 行为；
- 无可靠结果时不编造答案。

---

# 16. 推荐测试命令

执行前先确认命令和脚本实际存在。

## 16.1 Maven

```bash
./mvnw test
./mvnw verify
```

Windows：

```powershell
.\mvnw.cmd test
.\mvnw.cmd verify
```

---

## 16.2 指定模块或测试

```bash
./mvnw -pl backend test
./mvnw -Dtest=RefundApplicationServiceTest test
```

具体模块名以 `pom.xml` 为准。

---

## 16.3 前端

```bash
npm install
npm run lint
npm run test
npm run build
```

不要无必要重复执行 `npm install`，尤其在依赖已经存在时。

---

## 16.4 Docker Compose

```bash
docker compose config
docker compose up -d
docker compose ps
docker compose logs
```

不得无明确必要执行：

```bash
docker compose down -v
```

因为 `-v` 可能删除数据库卷和开发数据。

---

## 16.5 Agent 评测

推荐约定：

```bash
./scripts/eval/run-evals.sh
```

或：

```bash
python evals/runners/run_evals.py
```

实际命令以仓库脚本为准。

---

# 17. 配置与密钥

## 17.1 配置文件

建议：

```text
application.yml
application-local.yml
application-test.yml
.env.example
```

真实密钥只能通过：

- 环境变量；
- 本地未提交配置；
- 密钥管理系统；

提供。

---

## 17.2 禁止提交

不得提交：

```text
.env
application-secret.yml
真实数据库密码
真实 Redis 密码
模型 API Key
JWT 签名密钥
云服务访问密钥
生产连接地址
```

发现疑似密钥时应停止传播，并在汇报中指出。

---

## 17.3 示例配置

`.env.example` 只允许包含占位值：

```text
OPENAI_API_KEY=replace_me
MYSQL_PASSWORD=replace_me
REDIS_PASSWORD=replace_me
JWT_SECRET=replace_me
```

不能把真实值复制进去。

---

# 18. Git 操作约定

## 18.1 默认允许

可以执行只读或低风险操作：

```bash
git status
git diff
git log
git show
git branch --show-current
```

---

## 18.2 需要明确用户要求

以下操作只有用户明确要求发布或提交时才能执行：

```bash
git add
git commit
git push
git merge
git rebase
git tag
```

---

## 18.3 禁止破坏性操作

未经明确授权不得执行：

```bash
git reset --hard
git clean -fd
git push --force
git checkout -- .
git restore .
git branch -D
```

不能覆盖用户已有改动。

---

# 19. 开发任务工作流

每个任务按以下顺序执行：

```text
理解用户目标
→ 阅读相关规则文件
→ 查看工作区状态
→ 定位现有实现
→ 阅读相关调用链
→ 确认影响范围
→ 设计最小变更
→ 修改代码
→ 增加或更新测试
→ 执行相关验证
→ 查看最终差异
→ 汇报完成情况
```

---

## 19.1 修改前

应回答以下问题：

```text
当前功能在哪里实现？
谁调用它？
它依赖哪些表和接口？
是否涉及权限？
是否涉及资金或业务状态？
是否需要迁移？
现有测试覆盖了什么？
```

---

## 19.2 修改中

要求：

- 保持代码风格；
- 不做无关格式化；
- 不同时重构多个模块；
- 不静默改变接口语义；
- 不通过删除校验解决问题；
- 不引入未使用依赖；
- 不留下调试输出；
- 不写死密钥和本地路径。

---

## 19.3 修改后

检查：

```bash
git diff --check
git diff
git status --short
```

并运行与修改范围相符的测试。

---

# 20. 用户确认与审批的开发规则

## 20.1 用户确认

用户确认不能仅保存在对话文本中。

推荐保存：

```text
operation_id
operation_type
business_id
preview_snapshot
preview_version
confirmation_status
confirmation_token
expires_at
confirmed_at
```

执行时必须比较：

- 当前操作；
- 已确认预览；
- 当前业务状态；
- 当前金额；
- 当前政策版本。

任一关键字段变化，原确认失效。

---

## 20.2 人工审批

审批数据应包括：

```text
approval_id
operation_type
risk_level
operation_snapshot
status
applicant
approver
reason
created_at
approved_at
expired_at
```

Agent 工作流进入 `WAITING_APPROVAL` 后，应持久化并结束当前请求，不得持续占用线程等待。

审批结果到达后，应从持久化节点恢复。

---

# 21. 幂等约定

推荐幂等键：

```text
{sessionId}:{runId}:{operationType}:{businessId}
```

幂等表或业务表应能够区分：

```text
PROCESSING
SUCCEEDED
FAILED
```

重复调用时：

- `SUCCEEDED`：返回首次成功结果；
- `PROCESSING`：返回处理中；
- `FAILED`：根据失败类型决定是否允许重试；
- 不得创建第二条相同业务记录。

数据库唯一约束优于仅依赖内存判断。

---

# 22. 性能原则

第一阶段优先正确性，不进行过早优化。

需要关注：

- 避免重复模型调用；
- 避免重复向量检索；
- 避免无限 Agent 循环；
- 工具调用设置超时；
- 查询工具设置分页上限；
- 日志避免保存超大上下文；
- 模型调用不要放进数据库事务；
- 长任务使用可恢复状态，而不是长连接阻塞。

引入 Redis 缓存前，应说明：

- 缓存对象；
- Key；
- TTL；
- 一致性要求；
- 失效策略；
- 缓存穿透风险。

---

# 23. 不要做的事情

除非用户明确要求，否则不要：

- 拆成大量微服务；
- 引入 Kubernetes；
- 同时接入多个 Agent 框架；
- 自研向量数据库；
- 自研 Embedding 模型；
- 增加多 Agent 复杂协作；
- 引入消息队列处理简单同步流程；
- 为几个状态引入大型工作流平台；
- 把所有业务对象改造成复杂 DDD 聚合；
- 重写整个前端；
- 对整个项目执行无关格式化；
- 修改用户已有但与任务无关的代码；
- 使用模型生成结果替代确定性业务规则；
- 为了演示效果关闭权限、确认或审批。

---

# 24. 当前推荐开发阶段

如果项目尚未开始，按以下顺序建设。

## Phase 1：确定性业务后端

完成：

- 用户；
- 商品；
- 订单；
- 订单项；
- 物流；
- 售后申请；
- 工单；
- 基础权限；
- 基础业务 API。

这一阶段不接大模型。

---

## Phase 2：单 Agent Tool Calling

完成：

- Agent 对话接口；
- 会话持久化；
- 订单查询工具；
- 订单详情工具；
- 物流工具；
- 售后资格工具；
- 退款金额工具；
- 单 Agent 工具循环；
- 结构化输出。

---

## Phase 3：RAG

完成：

- 政策文档；
- Chunk；
- Embedding；
- 向量入库；
- 元数据过滤；
- 引用返回；
- 无证据降级。

---

## Phase 4：确认与审批

完成：

- 操作预览；
- 确认令牌；
- 预览版本；
- 高风险规则；
- 审批任务；
- 工作流中断；
- 工作流恢复。

---

## Phase 5：可观测性与评测

完成：

- Agent Run；
- Agent Step；
- Tool Call；
- Token；
- 延迟；
- Prompt 版本；
- 评测集；
- 安全测试；
- 对比报告。

---

## Phase 6：可选扩展

单 Agent 完整稳定后，再考虑：

- Python LangGraph 服务；
- MCP；
- 多 Agent；
- MQ；
- 分布式服务；
- 更复杂的推荐和运营 Agent。

---

# 25. 子目录规则

随着项目扩大，可以在子目录增加局部 `AGENTS.md`。

例如：

```text
backend/src/main/java/com/shoppilot/aftersales/AGENTS.md
backend/src/main/java/com/shoppilot/agent/AGENTS.md
frontend/AGENTS.md
evals/AGENTS.md
```

局部规则只作用于对应目录和子目录。

示例：

## `aftersales/AGENTS.md`

可规定：

- 所有金额使用 `BigDecimal`；
- 不允许 `double`；
- 所有写操作必须幂等；
- 状态更新必须带版本条件；
- 所有 Service 修改必须增加测试。

## `agent/AGENTS.md`

可规定：

- 模型输出必须通过 Schema 校验；
- 写工具不能由自由文本直接触发；
- 每个工具调用必须记录轨迹；
- Prompt 修改必须运行 Agent 评测。

## `frontend/AGENTS.md`

可规定：

- 使用 TypeScript；
- 不使用 `any`；
- API 调用集中管理；
- 写操作必须展示二次确认；
- 不在前端保存模型密钥。

---

# 26. 完成任务后的汇报格式

开发 Agent 完成工作后，应使用以下结构汇报。

```text
完成内容

- 实现了什么功能。
- 修复了什么问题。
- 增加了哪些安全或一致性处理。

主要变更

- path/to/file1
- path/to/file2
- path/to/test

验证结果

- 编译：通过 / 失败 / 未执行
- 单元测试：通过 / 失败 / 未执行
- 集成测试：通过 / 失败 / 未执行
- 前端构建：通过 / 失败 / 未涉及
- Agent 评测：通过 / 失败 / 未执行

未完成或风险

- 说明尚未处理的部分。
- 说明依赖的外部服务。
- 说明可能存在的兼容性问题。
```

禁止用以下模糊结论替代验证结果：

```text
应该能用
理论上没问题
大概完成了
看起来可以
```

---

# 27. 最终开发原则

在 ShopPilot 仓库中工作时，始终遵循：

```text
先阅读，再修改
先理解业务，再选择技术
优先最小变更
不覆盖用户已有工作
不让模型决定确定性业务
不让模型直接操作数据库
不信任用户提供的身份
不绕过确认和审批
写操作必须幂等
关键状态必须持久化
测试结果必须真实
未验证事项必须明确说明
```

项目成功标准不是功能数量，而是：

> Agent 能够在明确的权限边界、业务规则和状态工作流内，安全、可靠、可追踪地完成真实电商业务任务。
