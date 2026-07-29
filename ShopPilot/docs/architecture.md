# 系统架构说明

## 1. 当前状态与目标状态

### 1.1 当前已实现

- Spring Boot 单体应用入口；
- `common` 统一响应、基础错误码和全局异常处理；
- Spring Security 临时 Basic 保护与公开健康检查；
- MyBatis、Flyway、MySQL、Redis、Qdrant 的工程配置；
- `user_account` 初始迁移；
- Vue/Vite 前端底座和 Docker Compose 开发环境。

当前没有业务 Controller、Service、Mapper、Agent 或 RAG 实现。下文是目标架构，实施时按阶段逐步落地。

### 1.2 目标架构

采用模块化单体：一个 Spring Boot 进程承载确定性业务与 Agent 编排，MySQL 保存可靠状态，Redis 提供非关键缓存/协调，Qdrant 仅承载一个向量检索方案。

```mermaid
flowchart TB
    Browser["Vue Web"] --> API["Spring MVC API"]
    API --> Security["Spring Security / JWT"]
    Security --> Modules["业务应用模块"]
    API --> Agent["单 Agent 编排"]
    Agent --> Tools["受控业务工具适配"]
    Tools --> Modules

    Modules --> MySQL[("MySQL 8.4")]
    Agent --> MySQL
    Modules --> Redis[("Redis")]
    Agent --> Redis
    Agent --> Knowledge["知识检索模块"]
    Knowledge --> MySQL
    Knowledge --> Qdrant[("Qdrant")]

    Approval["人工审批入口"] --> API
    External["物流/退款外部系统（后续）"] <--> Modules
```

## 2. 核心设计原则

1. **模型理解，后端裁决**：身份、归属、资格、金额、风险、审批阈值、幂等和最终状态由 Java 业务代码决定。
2. **工具隔离权限**：Agent 只能调用白名单业务工具，不能使用 SQL、Shell、任意 URL 或通用数据库工具。
3. **状态必须持久化**：确认、审批、售后、工单和 Agent 工作流状态不可只存在对话上下文或 Redis。
4. **短事务**：模型、向量检索、物流查询和外部退款调用不放进数据库事务。
5. **先单体后拆分**：只有出现明确的独立扩缩容、故障隔离或团队边界需求时才考虑服务拆分。
6. **单一向量库**：当前选择 Qdrant，不同时接入 pgvector、Milvus 或 Elasticsearch Vector Search。

## 3. 逻辑分层

```text
Controller
  └─ 参数校验、认证主体、HTTP 状态、DTO
Application Service / Facade
  └─ 用例编排、事务、幂等、跨模块端口
Domain
  └─ 状态机、金额、资格、风险等确定性规则
Repository / External Client
  └─ MyBatis 持久化、Qdrant/物流/退款客户端
```

禁止的调用方式：

- Controller 直接调用 Mapper；
- Agent 直接调用 Mapper 或数据库；
- 一个模块直接引用另一个模块的 infrastructure/Mapper；
- 数据库 Entity 直接返回前端或发送给模型；
- 外部调用失败后直接把本地业务状态写成成功。

详细模块职责和依赖见 [modules.md](modules.md)。

## 4. 关键运行路径

### 4.1 普通查询

```text
HTTP 请求
→ JWT 解析
→ 当前用户安全上下文
→ Controller DTO 校验
→ Query Facade
→ 资源归属条件查询
→ 脱敏响应 DTO
→ 审计访问结果
```

### 4.2 受保护写操作

```text
读取最新状态
→ 资格/影响计算
→ 持久化版本化预览
→ 等待用户确认
→ 重新读取并比对快照
→ 确定性风险检查
→ 必要时持久化审批并中断
→ 幂等业务执行
→ 验证结果
→ 审计与最终响应
```

详细业务流程见 [business-process.md](business-process.md)，Agent 节点见 [agent-workflow.md](agent-workflow.md)。

## 5. 数据所有权

| 数据 | 真相来源 | 可缓存位置 | 说明 |
| --- | --- | --- | --- |
| 用户身份和角色 | MySQL / JWT 服务端验证 | SecurityContext | 不接受请求或模型提供的身份 |
| 订单、金额、售后状态 | MySQL | Redis 只读短缓存（后续） | 写操作前必须回源并校验版本 |
| 用户确认与审批 | MySQL | 不以 Redis 为唯一存储 | 需要过期时间和不可变快照 |
| Agent run/step/tool call | MySQL | 可做短期读取缓存 | 支持中断、恢复和审计 |
| 政策版本和有效期 | MySQL | Redis 可缓存元数据 | 由 MySQL 决定当前有效版本 |
| Embedding 向量 | Qdrant | Qdrant 内部 | payload 必须携带版本过滤信息 |
| 评测数据 | `evals/` 或隔离评测库 | 不使用生产缓存 | 不得包含真实用户数据 |

## 6. Redis 使用边界

引入具体 Redis 缓存前必须为每个用途记录 Key、TTL、一致性与失效策略。初期允许的用途：

- 登录限流、API 限流；
- 短期只读查询缓存；
- 非关键分布式锁/协调；
- Agent 流式响应的临时片段。

禁止只存在 Redis 的数据：确认、审批决定、幂等最终结果、退款状态、Agent 恢复节点和审计日志。

## 7. 外部系统集成边界

物流和支付退款客户端放在对应模块的 infrastructure 层，并满足：

- 显式连接/读取超时；
- 稳定的外部错误到内部错误码映射；
- 请求/回调签名验证；
- 外部请求号唯一约束；
- 回调幂等；
- 不记录访问令牌或支付敏感数据；
- 不在持有数据库行锁时等待远程响应。

第一阶段可以使用模拟客户端，但必须与真实客户端实现同一端口接口，不得在业务 Service 中散落模拟分支。

## 8. 可观测性

每个入口生成或接收 `traceId`；Agent 链路补充 `sessionId` 和 `runId`。日志和持久化轨迹至少关联：

- 当前用户内部标识；
- Controller/工作流节点；
- 工具名、耗时、结果状态和错误码；
- 模型名、Prompt 版本、Token 和延迟（接入模型后）；
- 业务编号和最终运行状态。

日志不得保存完整 Prompt/模型上下文、JWT、API Key、确认令牌原文、完整手机号/地址或支付信息。

## 9. 部署拓扑

本地通过 `docker-compose.yml` 启动 MySQL、Redis、Qdrant，并可选择构建前后端容器。生产部署暂不定义 Kubernetes；至少应把数据库、Redis、向量库和应用凭证外置，并为 Qdrant 增加鉴权、备份与网络隔离。

## 10. 架构决策记录

| 决策 | 选择 | 原因 | 复审条件 |
| --- | --- | --- | --- |
| 应用形态 | 模块化单体 | 业务尚在 Phase 1，事务和调试更简单 | 独立扩缩容或故障隔离需求明确 |
| Agent 形态 | 单 Agent + 显式工作流 | 工具权限和状态更易约束 | 单 Agent 稳定且有明确多角色价值 |
| 向量库 | Qdrant | Compose 已配置，满足单一方案原则 | 性能/运维评测证明不满足需求 |
| 状态存储 | MySQL 为真相来源 | 支持事务、约束、审计和恢复 | 不复审关键业务状态原则 |
| 高风险流程 | 预览、确认、审批、幂等执行 | 保护资金与状态一致性 | 不允许通过 Prompt 简化 |

