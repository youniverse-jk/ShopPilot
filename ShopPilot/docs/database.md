# 数据库表设计与数据字典

## 1. 文档定位与当前状态

本文是 ShopPilot 主业务数据库的设计基线、数据字典和迁移实施说明，设计依据为 [`docs/api.md`](api.md)、[`docs/business-process.md`](business-process.md) 与 [`docs/agent-workflow.md`](agent-workflow.md)。数据库结构的可执行事实以 `database/migrations/` 中的 Flyway 迁移为准；本文解释表为什么存在、字段承载什么业务事实，以及约束和索引为何如此设计。保留物理外键的逐项理由和未来拆分方案见 [`docs/foreign-key-evolution.md`](foreign-key-evolution.md)。

截至 2026-07-19，V002～V009 尚未部署到持久化或共享数据库，已按获批的 A、D、F 方案完成基线修订：

| 迁移 | 数据域 | 状态 |
| --- | --- | --- |
| `V001__init_schema.sql` | 初始用户账户 | 已存在，不修改 |
| `V002__extend_user_auth.sql` | 用户、角色、刷新令牌 | 已建立 |
| `V003__create_product_order_tables.sql` | 商品、订单、订单快照 | 已建立 |
| `V004__create_logistics_tables.sql` | 运单、分包、物流轨迹 | 已建立 |
| `V005__create_operation_aftersales_tables.sql` | 幂等、预览、售后、退款、回调、审计 | 已建立 |
| `V006__create_ticket_tables.sql` | 客服工单与事件 | 已建立 |
| `V007__create_agent_tables.sql` | Agent 会话、消息、运行与轨迹 | 已建立 |
| `V008__create_knowledge_tables.sql` | 政策版本、Chunk、异步任务 | 已建立 |
| `V009__create_approval_tables.sql` | 审批任务与事件 | 已建立 |

这些迁移只建立数据结构，不代表对应 Facade 已实现。业务代码启用前仍需完成实体、Mapper、事务、权限、状态机、并发和集成测试。

## 2. 数据库选型与全局设计

### 2.1 为什么选择 MySQL 8.4 与 InnoDB

主库使用 MySQL 8.4 LTS，所有业务表使用 InnoDB。选择原因：

- 订单、售后、退款、确认和审批需要 ACID 事务、行级锁与崩溃恢复；
- InnoDB 支持 MVCC，适合读多写少的订单查询及并发状态变更；
- MySQL 8 正式执行 `CHECK` 约束，可在领域服务之外阻止负金额、非法数量和越界状态；
- `JSON` 适合不可变预览、审批快照和脱敏元数据，但核心筛选字段仍保持关系型列；
- Flyway 能保证迁移顺序和已执行脚本不可变。

Docker 开发环境显式设置 `--default-storage-engine=INNODB`。迁移文件不重复声明 `ENGINE`、字符集和排序规则，以保持 H2 MySQL 模式的基础兼容；生产建库必须通过数据库基线配置保证这些默认值，不能依赖个人客户端默认配置。

### 2.2 字符集、排序规则和业务号

| 项目 | 约定 | 设计原因 |
| --- | --- | --- |
| 字符集 | `utf8mb4` | 完整支持中文、Emoji 和 Unicode，不使用已过时的 MySQL `utf8` 三字节实现 |
| 默认排序规则 | `utf8mb4_0900_ai_ci` | 用户输入名称和标题采用自然、不区分大小写搜索语义 |
| 外部业务号 | `VARCHAR(32)`，应用层生成并校验规范格式 | API 不暴露自增主键；规范化格式避免排序规则导致大小写歧义 |
| 摘要 | `CHAR(64)` | 保存 SHA-256 十六进制摘要，不保存令牌或敏感原文 |

所有业务号必须由服务端生成，不接受客户端指定。建议固定为小写技术前缀或大写业务前缀加不可预测随机体，例如 `op_01J...`、`ORD...`；同一类编号必须统一大小写。若未来允许大小写敏感的任意编号，需要单独迁移列排序规则或使用二进制列，不能静默改变现有唯一语义。

### 2.3 时间、金额、状态和版本

| 类型 | 存储约定 | 说明 |
| --- | --- | --- |
| 时间点 | `TIMESTAMP(3)`，UTC | JDBC 使用 `serverTimezone=UTC`；API 输出 ISO-8601 UTC。业务日期单独使用 `DATE` |
| 金额 | `DECIMAL(19,2)` + `currency CHAR(3)` | Java 必须使用 `BigDecimal`；禁止 `double`；同一聚合中的币种必须一致 |
| 状态 | `VARCHAR(32)` + `CHECK` | 可读、可审计；新增状态必须通过迁移和枚举评审，不允许自由字符串 |
| 乐观锁 | `version BIGINT NOT NULL DEFAULT 0` | 更新使用 `WHERE id=? AND version=? AND status=?`；成功后 `version=version+1` |
| 创建/更新时间 | `created_at`, `updated_at` | 由应用明确维护；不使用数据库 `ON UPDATE`，避免测试库与生产行为不同 |

### 2.4 内部主键与删除策略

- 每张主业务表使用 `BIGINT AUTO_INCREMENT` 内部主键，便于聚簇索引和表内连接；内部 ID 不进入 API、Prompt 或模型工具参数。
- 订单、事件、售后、退款、Operation、审批、Agent 轨迹和审计记录不硬删除。终止使用状态列表达，超期数据按合规策略归档。
- 商品和知识文档使用状态停用，不因“下架”删除历史订单快照或政策引用。
- 只有明确的短期技术记录（例如已过期幂等记录）可由受控清理任务删除，且不得删除 `PROCESSING` 状态。

### 2.5 JSON、密文和文本

- `JSON` 只用于不可变快照、规则代码集合、恢复上下文或非核心元数据；所有需要筛选、排序、唯一约束的字段必须单独建列。
- 密码只保存强哈希；refresh token、确认令牌只保存摘要；手机号、地址、运单号和可恢复的 Agent 原文使用应用层信封加密，并保存 `encryption_key_version`。
- `content_redacted`、`input_redacted`、`output_redacted` 仅保存通过脱敏和长度限制的内容，不是完整原文备份。
- 审计和事件表不得保存 JWT、API Key、确认令牌、支付凭据、完整地址或完整模型上下文。

## 3. 物理外键与逻辑外键策略

### 3.1 两类关系的使用边界

本设计不会把所有 `*_id` 都机械地建成数据库外键：

- **物理外键**用于同一数据域内、生命周期稳定且必须同时存在的父子关系，例如订单项到订单、事件到业务聚合、Chunk 到文档。作用是阻止孤儿记录。
- **逻辑外键**用于跨未来服务边界、多态引用和外部系统引用。跨服务关系保存稳定的 `*_no` 业务编号，不保存另一服务的自增主键；它们由命令入口校验、事件同步、幂等处理、定期一致性检查和契约测试保证。
- 所有物理外键均不使用级联删除。删除或归档必须由显式业务用例处理，避免误删资金和审计链路。
- 当前共保留 21 个服务内物理外键；Operation 与售后、退款、工单、Agent、审批之间的 5 个跨服务外键已取消。边界变化时按独立演进文档重新评审，不能直接照搬到分库环境。

### 3.2 主要逻辑外键清单

| 子表字段 | 逻辑目标 | 不使用物理 FK 的原因 | 必须执行的校验 |
| --- | --- | --- | --- |
| `shop_order.owner_user_no` | `user_account.user_no` | 用户域与订单域解耦；账户禁用不能删除订单 | 创建时校验用户存在；所有用户查询同时带归属条件 |
| `order_item.product_no` | `product.product_no` | 订单已保存商品快照，商品归档不能破坏历史订单 | 下单时校验商品；历史读取以快照为准 |
| `logistics_shipment.order_no` | `shop_order.order_no` | 物流域独立接收提供方数据 | 创建运单时按订单号查询并校验 |
| `logistics_shipment_item.order_item_no` | `order_item.order_item_no` | 跨订单/物流域，允许独立归档 | 校验订单归属与分配数量总和；消费订单快照事件后再落库 |
| `operation_preview.owner_user_no` | `user_account.user_no` | Operation 统一服务多个业务域 | 身份只来自认证上下文，查询必须带 owner |
| `operation_preview.business_type/business_ref` | 订单项、订单或其他业务资源 | 多态引用无法安全使用单一物理 FK | 创建和确认时按 `business_type` 使用白名单解析器重新读取 |
| `after_sales_request.owner_user_no/order_no/order_item_no` | 用户、订单、订单项业务号 | 售后域需要独立状态机和归档 | 创建命令中校验归属、状态、版本和数量，并保存校验快照 |
| `after_sales_request.operation_no` | `operation_preview.operation_no` | Operation 与售后可独立部署/拆库 | 创建时校验已确认预览；业务号唯一保证一个预览只落一条申请 |
| `refund_record.after_sales_no/order_no` | 售后申请、订单业务号 | 退款按方案 D 作为独立服务边界 | 执行前核对售后快照、订单、币种与金额；成功后发布退款事件 |
| `provider_callback_event.business_type/business_ref` | 退款或物流资源 | 外部回调为多态引用且可能先收到未知编号 | 仅在验签后解析；未知编号记录并告警，不自动建业务数据 |
| `customer_ticket.owner_user_no/order_no/assignee_user_no` | 用户、订单、客服账户业务号 | 工单跨用户、订单、客服模块 | 创建、分配、查询分别进行角色和归属校验 |
| `customer_ticket.operation_no` | `operation_preview.operation_no` | 工单与 Operation 可独立部署 | 创建时校验确认状态；业务号唯一防止预览重复落单 |
| `audit_log.actor_ref/resource_ref` | 任意主体/资源 | 审计记录必须在资源归档后仍可读 | 使用类型 + 外部引用，不反向驱动业务更新 |
| `agent_session.owner_user_no` | `user_account.user_no` | Agent 会话域独立保留 | 每个 API 先校验 session owner |
| `agent_message.run_id` | `agent_run.id` | 消息先落库、Run 后创建，存在事务顺序环 | 同一事务创建后回填；定期检查悬空 run_id |
| `agent_pending_operation.operation_no/approval_no` | Operation、审批业务号 | Agent 工作流必须可独立恢复，不能依赖其他库主键 | 进入等待时绑定并校验引用；恢复时重新读取最新状态 |
| `knowledge_document.created_by_user_no/updated_by_user_no` | `user_account.user_no` | 管理员账号禁用不应破坏政策版本 | 命令入口校验管理角色并记录不可变操作者业务号 |
| `approval_task.operation_no` | `operation_preview.operation_no` | 审批与 Operation 可独立部署/拆库 | 创建审批时校验快照摘要；业务号唯一防重复审批 |
| `approval_task.applicant_user_no/approver_user_no` | `user_account.user_no` | 审批记录需长期保留，账户状态可变化 | 决策时验证审批角色，禁止申请人自批的规则由服务端执行 |
| `approval_event.actor_user_no` | `user_account.user_no` | 审批轨迹长期保留且可跨用户库归档 | 写事件前从可信身份上下文取得；系统事件允许为空 |

## 4. API 与数据表映射

| API 能力 | 主要读取表 | 主要写入表 | 一致性重点 |
| --- | --- | --- | --- |
| 登录/刷新/登出 | `user_account`, `user_role`, `auth_refresh_token` | `auth_refresh_token`, `audit_log`, `idempotency_record` | 令牌族轮换、重放吊销、不可记录原文 |
| 商品列表/详情 | `product`, `product_category` | 无 | 只返回活动商品，游标使用稳定复合排序 |
| 我的订单/详情 | `shop_order`, `order_item` | 无 | `owner_user_no` 必须来自认证上下文映射 |
| 订单物流 | 订单、运单、分包、物流事件 | 无 | 区分已建单、已揽收、运输中、派送与签收 |
| 售后资格检查 | 订单、订单项、政策元数据、活动售后 | 默认无 | `calculationRef` 是短期缓存引用，不是资格凭证 |
| 售后/工单预览 | 业务事实、政策、活动记录 | `operation_preview`, `idempotency_record`, `audit_log` | 快照与摘要绑定，一次性确认令牌只存摘要 |
| Operation 确认/取消 | `operation_preview`, 审批与目标资源 | 售后/工单、事件、审计、幂等 | 版本、状态、归属、过期、审批和幂等全部重检 |
| 售后/工单查询 | 对应主表和事件表 | 无 | 事件可见性与所有权过滤 |
| 审批决定 | `approval_task`, `operation_preview` | `approval_task`, `approval_event`, `audit_log`, `idempotency_record` | 决定幂等；通过不等于业务执行成功 |
| 政策检索 | `knowledge_document`, `knowledge_chunk` + Qdrant | 可选脱敏审计 | MySQL 二次确认当前有效版本，向量结果不直接作为授权 |
| 知识管理 | 知识三表 | 知识三表、幂等、审计 | 正文校验、版本谱系、单活动任务、原子发布 |
| Agent 会话/消息/Run | Agent 六表、Operation | Agent 六表、幂等、审计 | 消息与 Run 同事务；中断状态可恢复；轨迹脱敏 |
| 退款/物流回调 | `provider_callback_event`, 退款/物流表 | 回调收件表、退款/物流事件、审计 | 原始体先验签，提供方事件号唯一，终态不可覆盖 |

## 5. 数据关系总览

```mermaid
erDiagram
    USER_ACCOUNT ||--o{ USER_ROLE : physical
    USER_ACCOUNT ||--o{ AUTH_REFRESH_TOKEN : physical
    PRODUCT_CATEGORY ||--o{ PRODUCT : physical
    PRODUCT_CATEGORY ||--o{ PRODUCT_CATEGORY : physical_parent
    SHOP_ORDER ||--|{ ORDER_ITEM : physical
    SHOP_ORDER ||--o| ORDER_SHIPPING_ADDRESS : physical
    LOGISTICS_SHIPMENT ||--o{ LOGISTICS_SHIPMENT_ITEM : physical
    LOGISTICS_SHIPMENT ||--o{ LOGISTICS_EVENT : physical
    AFTER_SALES_REQUEST ||--o{ AFTER_SALES_EVENT : physical
    CUSTOMER_TICKET ||--o{ TICKET_EVENT : physical
    AGENT_SESSION ||--o{ AGENT_MESSAGE : physical
    AGENT_SESSION ||--o{ AGENT_RUN : physical
    AGENT_RUN ||--o{ AGENT_STEP : physical
    AGENT_RUN ||--o{ AGENT_TOOL_CALL : physical
    AGENT_RUN ||--o{ AGENT_PENDING_OPERATION : physical
    KNOWLEDGE_DOCUMENT ||--o{ KNOWLEDGE_CHUNK : physical
    KNOWLEDGE_DOCUMENT ||--o{ KNOWLEDGE_JOB : physical
    APPROVAL_TASK ||--o{ APPROVAL_EVENT : physical
```

图中只画物理外键，跨域逻辑关系见 3.2 节。

## 6. 用户与认证域

### 6.1 `user_account`

**存在意义**：认证主体的根表，保存登录所需的最小账户信息。它不保存角色数组、订单或业务权限快照，避免账户记录成为万能对象。

| 字段 | 类型 | 含义与设计理由 |
| --- | --- | --- |
| `id` | `BIGINT` | 内部主键，仅供数据库关联 |
| `user_no` | `VARCHAR(32) NULL` | 对外不可枚举用户号；因 V001 可能已有数据，V002 先允许空，回填后再收紧 |
| `username` | `VARCHAR(64)` | 登录名；唯一。规范化策略必须在注册功能实现前固定 |
| `password_hash` | `VARCHAR(255)` | 自描述强密码哈希，预留算法参数长度；严禁明文和可逆加密 |
| `display_name` | `VARCHAR(128)` | `/users/me` 展示名称，不参与认证或权限判断 |
| `status` | `VARCHAR(32)` | `ACTIVE/LOCKED/DISABLED`；控制能否认证，不代表业务资源是否删除 |
| `last_login_at` | `TIMESTAMP(3) NULL` | 最近成功登录时间，仅用于安全提示和审计 |
| `version` | `BIGINT` | 账户状态并发修改的乐观锁 |
| `created_at/updated_at` | `TIMESTAMP` | 账户创建与最后变更时间；保留 V001 类型以避免修改历史迁移 |

索引：`uk_user_account_username` 支持唯一登录；`uk_user_account_user_no` 支持外部编号定位并允许迁移期间多条 `NULL`。逻辑要求：业务启用用户号前完成回填并新增 `NOT NULL` 迁移。

### 6.2 `user_role`

**存在意义**：把多角色授权从账户表拆出，避免逗号字符串或 JSON 角色导致索引、唯一性和审计困难。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 内部主键 |
| `user_id` | `BIGINT` | 物理 FK → `user_account.id` |
| `role_code` | `VARCHAR(32)` | `USER/CUSTOMER_SERVICE/APPROVER/KNOWLEDGE_ADMIN/ADMIN`，由 CHECK 限定 |
| `created_at` | `TIMESTAMP(3)` | 角色授予时间 |

唯一约束 `uk_user_role(user_id, role_code)` 防止重复授权。角色撤销应留下审计日志；如未来需要角色有效期和授予人，再通过新迁移增加，不复用 `created_at` 表达多种语义。

### 6.3 `auth_refresh_token`

**存在意义**：实现 refresh token 轮换、令牌族重放检测和按设备会话吊销。只保存摘要，数据库泄露时不能直接拿到令牌。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/token_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与不可枚举外部编号 |
| `user_id` | `BIGINT` | 物理 FK → 账户 |
| `token_hash` | `CHAR(64)` | refresh token 的安全摘要，全局唯一 |
| `family_no` | `VARCHAR(32)` | 同一次登录轮换链的族编号；检测旧令牌重放时吊销整族 |
| `status` | `VARCHAR(32)` | `ACTIVE/USED/REVOKED/EXPIRED` |
| `expires_at` | `TIMESTAMP(3)` | 绝对过期时间，CHECK 保证晚于创建时间 |
| `used_at/revoked_at` | `TIMESTAMP(3) NULL` | 首次轮换使用和吊销时间，分别保留语义 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 发行及状态更新时间 |

索引：令牌摘要唯一用于认证；`family_no,status` 用于族吊销；`user_id,status,expires_at` 用于设备会话管理和过期清理。

## 7. 商品与订单域

### 7.1 `product_category`

**存在意义**：提供商品分组和政策检索分类。`after_sales_policy_type` 只是召回过滤条件，不是售后资格判定结果。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/category_code` | `BIGINT` / `VARCHAR(64)` | 内部主键与稳定分类代码；代码唯一 |
| `name` | `VARCHAR(128)` | 展示名称 |
| `parent_id` | `BIGINT NULL` | 自关联物理 FK，表达分类树；根节点为空 |
| `after_sales_policy_type` | `VARCHAR(32)` | 默认政策类型筛选值 |
| `status` | `VARCHAR(32)` | `ACTIVE/INACTIVE`，停用不删除历史分类 |
| `version` | `BIGINT` | 分类变更乐观锁 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 审计时间 |

索引：分类代码唯一；`parent_id,status` 支持按父节点读取有效子类。应用层必须阻止分类环和过深层级，单靠 FK 无法表达该规则。

### 7.2 `product`

**存在意义**：保存当前可售商品视图。历史订单不能根据此表当前价格或名称重算，所以订单项另存快照。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/product_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 商品号；商品号唯一 |
| `category_id` | `BIGINT` | 物理 FK → 商品分类 |
| `name` | `VARCHAR(255)` | 当前商品名 |
| `sale_price` | `DECIMAL(19,2)` | 当前展示价，CHECK 非负，不是历史结算依据 |
| `currency` | `CHAR(3)` | ISO 4217 币种，默认 `CNY` |
| `status` | `VARCHAR(32)` | `DRAFT/ACTIVE/INACTIVE` |
| `version` | `BIGINT` | 商品编辑乐观锁 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 审计时间 |

索引：商品号唯一；`category_id,status,id` 覆盖商品列表的分类、状态和稳定游标查询。

### 7.3 `shop_order`

**存在意义**：订单聚合根，保存归属、三组正交状态和金额总账快照。表名避开保留词 `order`。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/order_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 订单号；订单号唯一 |
| `owner_user_no` | `VARCHAR(32)` | 逻辑引用 → `user_account.user_no`；所有普通用户查询必须作为首要过滤条件 |
| `status` | `VARCHAR(32)` | 总体生命周期：创建、支付、履约、取消或关闭 |
| `payment_status` | `VARCHAR(32)` | 支付/退款维度：未付、已付、部分退款、全额退款 |
| `fulfillment_status` | `VARCHAR(32)` | 履约维度：未履约、已建运单、已发货、已签收、异常 |
| `currency` | `CHAR(3)` | 订单币种，所有订单项和退款必须一致 |
| `goods_amount` | `DECIMAL(19,2)` | 优惠前商品金额合计 |
| `discount_amount` | `DECIMAL(19,2)` | 订单优惠合计 |
| `shipping_amount` | `DECIMAL(19,2)` | 实收运费 |
| `paid_amount` | `DECIMAL(19,2)` | 实际支付金额，是退款上限的基础 |
| `refunded_amount` | `DECIMAL(19,2)` | 已成功退款累计值，不包括处理中退款 |
| `paid_at/delivered_at/closed_at` | `TIMESTAMP(3) NULL` | 对应业务事实发生时间，不使用 `updated_at` 代替 |
| `version` | `BIGINT` | 预览与确认之间校验状态/金额是否变化 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 创建和最后业务变更时间 |

CHECK 同时保证所有金额非负、`refunded_amount <= paid_amount`。索引 `owner_user_no,created_at DESC,id DESC` 支持“我的订单”稳定游标；增加 `status` 的复合索引用于状态筛选。不能只按 `order_no` 查询后再在内存判断归属。

### 7.4 `order_item`

**存在意义**：保存下单时不可变商品事实，也是第一阶段售后的最小申请单位。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/order_item_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 订单项号 |
| `order_id` | `BIGINT` | 物理 FK → `shop_order`；订单至少一个订单项由业务事务保证 |
| `product_no` | `VARCHAR(32)` | 逻辑引用 → 当前商品业务号，仅用于追踪；商品变化不影响快照 |
| `product_name_snapshot` | `VARCHAR(255)` | 下单时商品名称 |
| `category_code_snapshot` | `VARCHAR(64)` | 下单时售后政策分类，避免商品转类改变历史资格 |
| `quantity` | `INT` | 购买数量，CHECK > 0 |
| `unit_price` | `DECIMAL(19,2)` | 下单时单价 |
| `discount_amount` | `DECIMAL(19,2)` | 分摊到订单项的优惠 |
| `paid_amount` | `DECIMAL(19,2)` | 订单项实付金额快照 |
| `after_sales_quantity` | `INT` | 已被有效售后占用/完成的数量；CHECK 位于 0 与购买数量之间 |
| `version` | `BIGINT` | 并发售后申请和数量占用的乐观锁 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 审计时间 |

索引：订单项号唯一；`order_id,id` 支持详情顺序读取；`product_no,id` 支持问题商品追溯。金额分摊精度与尾差规则必须由领域服务固定。

### 7.5 `order_shipping_address`

**存在意义**：保存每个订单一份不可变收货地址快照。不能关联“用户当前地址”，否则用户改地址会污染历史订单和物流证据。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 内部主键 |
| `order_id` | `BIGINT` | 物理 FK 且唯一，表达订单 0..1 份地址快照 |
| `recipient_name_ciphertext` | `VARCHAR(1024)` | 收件人姓名密文 |
| `mobile_ciphertext` | `VARCHAR(1024)` | 手机号密文 |
| `province/city/district` | `VARCHAR(64)` | 低敏行政区，用于有限运营统计；仍需控制访问 |
| `address_detail_ciphertext` | `VARCHAR(2048)` | 详细地址密文 |
| `postal_code` | `VARCHAR(16) NULL` | 邮编，可空，不作为身份标识 |
| `encryption_key_version` | `VARCHAR(32)` | 信封加密密钥版本，支持轮换和重加密 |
| `created_at` | `TIMESTAMP(3)` | 快照创建时间；无 `updated_at` 强调不可变 |

密钥不进入数据库、仓库或日志。API 只返回脱敏值，Agent 默认不接收完整地址。

## 8. 物流域

### 8.1 `logistics_shipment`

**存在意义**：表示一个真实包裹/运单。订单与运单是一对多，不能把单个运单号直接放在订单表上，否则无法表达拆包和部分发货。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/shipment_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与系统运单业务号 |
| `order_no` | `VARCHAR(32)` | 跨订单服务逻辑引用；创建时校验订单存在并保存业务号 |
| `carrier_code` | `VARCHAR(32)` | 规范化承运商代码，用于适配器路由 |
| `tracking_no_ciphertext` | `VARCHAR(1024)` | 运单号密文，展示时脱敏 |
| `tracking_no_hash` | `CHAR(64)` | 规范化运单号摘要，用于查重，不支持反解 |
| `encryption_key_version` | `VARCHAR(32)` | 密文密钥版本 |
| `status` | `VARCHAR(32)` | `LABEL_CREATED/PICKED_UP/IN_TRANSIT/OUT_FOR_DELIVERY/DELIVERED/EXCEPTION` |
| `estimated_delivery_at` | `TIMESTAMP(3) NULL` | 提供方预计送达时间，不代表承诺 |
| `picked_up_at/delivered_at` | `TIMESTAMP(3) NULL` | 已揽收与已签收事实时间，避免从状态更新时间猜测 |
| `provider_updated_at` | `TIMESTAMP(3) NULL` | 提供方数据时间，用于拒绝乱序旧事件 |
| `version` | `BIGINT` | 运单状态乐观锁 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 本地创建和更新时间 |

唯一约束 `carrier_code,tracking_no_hash` 防止同一承运商重复建单。`order_no,created_at,id` 支持订单物流列表；`status,updated_at,id` 支持异常和超时扫描。

### 8.2 `logistics_shipment_item`

**存在意义**：连接运单和订单项并记录分配数量，支持一个订单拆包以及一个订单项按数量分进不同包裹。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 内部主键 |
| `shipment_id` | `BIGINT` | 物理 FK → 运单 |
| `order_item_no` | `VARCHAR(32)` | 跨订单服务逻辑引用 → 订单项业务号 |
| `quantity` | `INT` | 该包裹包含的订单项数量，CHECK > 0 |
| `created_at` | `TIMESTAMP(3)` | 分配建立时间 |

唯一约束 `shipment_id,order_item_no` 避免同一包裹重复行；反向索引支持从订单项查询包裹。应用必须基于订单服务返回的版本化快照保证该订单项所有包裹分配量总和不超过购买数量，并保证运单与订单项属于同一订单。

### 8.3 `logistics_event`

**存在意义**：只追加物流轨迹，保留提供方事件顺序和原始内容摘要。运单主表只保存当前状态，事件表保存“如何到达当前状态”。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 内部事件序号，可作为同毫秒事件的稳定次序 |
| `shipment_id` | `BIGINT` | 物理 FK → 运单 |
| `provider_event_id` | `VARCHAR(128)` | 提供方事件号；与运单组成唯一键用于重放去重 |
| `status` | `VARCHAR(32)` | 此事件表达的标准物流状态 |
| `description` | `VARCHAR(1000)` | 用户可见、已清洗的轨迹说明 |
| `location` | `VARCHAR(255) NULL` | 脱敏后的节点位置 |
| `occurred_at` | `TIMESTAMP(3)` | 提供方声明的事件发生时间 |
| `raw_payload_checksum` | `CHAR(64)` | 原始请求体摘要，用于排查相同事件号不同内容 |
| `created_at` | `TIMESTAMP(3)` | 本地入库时间，可用于判断延迟 |

时间线索引 `shipment_id,occurred_at DESC,id DESC` 同时支持 API 倒序读取和稳定游标。状态推进必须比较 `occurred_at/provider_updated_at`，晚到的旧事件可保留但不能回退运单终态。

## 9. 幂等、Operation 与售后域

### 9.1 `idempotency_record`

**存在意义**：为所有写 API、内部业务工具和外部回调原子分配执行权。它解决网络重试和并发重复请求，不替代业务唯一约束。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 内部主键 |
| `principal_type/principal_ref` | `VARCHAR(32/128)` | 调用主体类型与稳定引用，例如 `USER + userNo`、`PROVIDER + code` |
| `operation_scope` | `VARCHAR(160)` | HTTP 方法 + 规范化路径或内部命令名，防止同一个 key 跨动作复用 |
| `idempotency_key` | `VARCHAR(128)` | 客户端/服务端幂等键，日志只允许必要脱敏显示 |
| `request_hash` | `CHAR(64)` | 规范化语义请求摘要；同 key 不同摘要返回冲突 |
| `status` | `VARCHAR(32)` | `PROCESSING/SUCCEEDED/FAILED` |
| `response_status` | `SMALLINT NULL` | 首次 HTTP 状态，用于安全重放；CHECK 100–599 |
| `result_type/result_ref` | `VARCHAR(64/128) NULL` | 首次结果的安全引用，不缓存秘密响应正文 |
| `failure_code` | `VARCHAR(64) NULL` | 稳定失败码，供重试策略判断 |
| `retryable` | `BOOLEAN` | 是否允许受控重试；不能仅从 HTTP 码推导 |
| `expires_at` | `TIMESTAMP(3)` | 保留期限；必须晚于创建时间且不短于关联操作恢复期 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 取得执行权及最后状态更新时间 |

四元唯一键 `principal_type,principal_ref,operation_scope,idempotency_key` 是并发控制核心。清理索引按 `status,expires_at,id` 扫描；结果引用索引用于恢复和排障。任何 `PROCESSING` 超时必须告警而不是直接删除。

### 9.2 `operation_preview`

**存在意义**：统一承载售后、工单等受保护写操作的版本化预览、用户确认、审批等待、执行结果和失败。它是 `/operations/{operationId}` 的权威状态来源，但不保存任意代码或可执行 SQL。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/operation_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API `operationId` |
| `owner_user_no` | `VARCHAR(32)` | 逻辑引用 → 确认用户业务号，禁止从请求体获取 |
| `operation_type` | `VARCHAR(64)` | 白名单动作，如 `CREATE_AFTER_SALES/CREATE_TICKET` |
| `business_type/business_ref` | `VARCHAR(32/64)` | 多态目标类型与外部业务号；由白名单解析器读取 |
| `preview_version` | `INT` | 预览内容版本，从 1 开始；内容变化必须递增并重新确认 |
| `preview_snapshot` | `JSON` | 金额、数量、状态、政策和关键资源版本的不可变规范快照 |
| `snapshot_hash` | `CHAR(64)` | 规范化快照摘要，确认和审批时快速比对 |
| `confirmation_token_hash` | `CHAR(64)` | 一次性确认挑战摘要，绝不保存原文 |
| `token_issued_at` | `TIMESTAMP(3)` | 当前挑战签发时间，用于限流和安全审计 |
| `status` | `VARCHAR(32)` | 等待确认、已确认、待审批、处理中、成功、失败、取消或过期 |
| `expires_at` | `TIMESTAMP(3)` | 预览/确认有效期，CHECK 晚于创建时间 |
| `confirmed_at/completed_at` | `TIMESTAMP(3) NULL` | 用户确认及终态完成时间 |
| `result_type/result_ref` | `VARCHAR(64/128) NULL` | 成功业务资源类型与编号 |
| `result_snapshot` | `JSON NULL` | API 所需的受控成功结果，不包含秘密或完整实体 |
| `failure_code` | `VARCHAR(64) NULL` | 结构化失败码 |
| `failure_retryable` | `BOOLEAN` | 是否允许重新处理同一操作 |
| `failure_summary` | `VARCHAR(500) NULL` | 可安全展示的失败摘要，不含堆栈/SQL |
| `active_slot` | `TINYINT NULL` | 活动态固定为 1，终态置 NULL；利用唯一键模拟部分唯一索引 |
| `version` | `BIGINT` | `resourceVersion` 的数据库来源 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 创建及最后状态变更时间 |

唯一键 `owner_user_no,operation_type,business_type,business_ref,active_slot` 保证同一用户/对象/动作最多一个活动预览；MySQL 允许多个 `NULL`，因此历史终态可保留。确认挑战重签只替换摘要、更新时间并递增 `version`，旧摘要立即失效。按用户状态、过期时间和结果引用分别建立索引，匹配查询、过期扫描和结果恢复。

### 9.3 `after_sales_request`

**存在意义**：售后申请聚合根，保存确定性资格检查后真正提交的业务状态。Operation 是通用确认容器，售后表才是售后状态和金额的业务事实。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/after_sales_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 售后号 |
| `owner_user_no/order_no/order_item_no` | `VARCHAR(32)` | 指向用户、订单、订单项的跨服务业务号；命令入口校验三者归属一致 |
| `operation_no` | `VARCHAR(32)` | 逻辑引用且唯一；一个已确认预览只能创建一次申请 |
| `type` | `VARCHAR(32)` | `REFUND_ONLY/RETURN_AND_REFUND/EXCHANGE` |
| `status` | `VARCHAR(32)` | 售后状态机当前状态，由 CHECK 固定发布值 |
| `reason_code` | `VARCHAR(64)` | 稳定申请原因码，不使用自然语言驱动流程 |
| `quantity` | `INT` | 申请数量，CHECK > 0，并需与订单项可用数量比较 |
| `currency` | `CHAR(3)` | 申请币种，必须等于订单币种 |
| `requested_refund_amount` | `DECIMAL(19,2)` | 预览/提交时确定性申请金额，非负 |
| `approved_refund_amount` | `DECIMAL(19,2) NULL` | 审核批准金额；未决定时为空，不用 0 表示未知 |
| `policy_document_no/policy_version` | `VARCHAR(32/64)` | 资格计算采用的具体政策引用，即使政策停用也保留 |
| `order_version_snapshot/item_version_snapshot` | `BIGINT` | 确认时的资源版本，执行前必须与当前值比较 |
| `active_slot` | `TINYINT NULL` | 活动申请为 1，终态置 NULL；第一阶段每订单项最多一条活动申请 |
| `submitted_at` | `TIMESTAMP(3)` | 实际提交时间，不等同于预览创建时间 |
| `completed_at/cancelled_at` | `TIMESTAMP(3) NULL` | 完成或取消事实时间 |
| `version` | `BIGINT` | 售后状态并发更新版本 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 记录审计时间 |

`order_item_no,active_slot` 数据库唯一约束防止并发重复申请，不能只做“先查后插”。进入 `COMPLETED/REJECTED/CANCELLED/FAILED` 等业务终态时，领域服务必须在同一事务把 `active_slot` 置空。用户、状态、订单和订单项索引覆盖列表、详情和重复检查。

### 9.4 `after_sales_event`

**存在意义**：只追加售后时间线，记录每次状态转换由谁、因何发生。主表保存当前状态，事件表用于用户时间线、审计和状态机排障。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 同时间事件的稳定顺序 |
| `after_sales_id` | `BIGINT` | 物理 FK → 售后申请 |
| `event_type` | `VARCHAR(64)` | 稳定事件代码，如提交、审核、收货、退款成功 |
| `from_status/to_status` | `VARCHAR(32)` | 转换前后状态；创建事件的 `from_status` 可空 |
| `operator_type/operator_ref` | `VARCHAR(32/128)` | 操作者类型与稳定引用，可表示用户、客服、系统或提供方 |
| `reason_code` | `VARCHAR(64) NULL` | 稳定原因码 |
| `user_visible_summary` | `VARCHAR(500)` | 已脱敏用户可见说明，与内部原因分离 |
| `metadata` | `JSON NULL` | 限长的非核心补充信息 |
| `occurred_at` | `TIMESTAMP(3)` | 业务事件发生时间 |
| `created_at` | `TIMESTAMP(3)` | 本地写入时间 |

索引 `after_sales_id,occurred_at,id` 直接匹配详情 API 的升序时间线。事件禁止 UPDATE/DELETE；纠错通过追加补偿事件完成。

### 9.5 `refund_record`

**存在意义**：退款是独立的外部资金状态机；售后“批准”不等于支付通道“退款成功”。单独建表可隔离重试、回调与财务审计。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/refund_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与本地退款号 |
| `after_sales_no` | `VARCHAR(32)` | 跨售后服务逻辑引用 → 售后申请业务号 |
| `order_no` | `VARCHAR(32)` | 跨订单服务逻辑引用，便于对账和金额累计 |
| `amount/currency` | `DECIMAL(19,2)` / `CHAR(3)` | 最终确定性退款金额与币种；金额 CHECK > 0 |
| `status` | `VARCHAR(32)` | `PENDING/PROCESSING/SUCCEEDED/FAILED/CANCELLED` |
| `provider_code` | `VARCHAR(32)` | 支付/退款通道路由代码 |
| `provider_request_no` | `VARCHAR(128)` | 发往提供方的幂等请求号；与 provider 唯一 |
| `provider_refund_no` | `VARCHAR(128) NULL` | 提供方退款结果号；收到后与 provider 唯一 |
| `failure_code` | `VARCHAR(64) NULL` | 结构化通道失败码映射 |
| `retryable` | `BOOLEAN` | 失败是否允许受控重试 |
| `attempt_count` | `INT` | 已执行尝试次数，CHECK 非负且必须受配置上限控制 |
| `next_retry_at` | `TIMESTAMP(3) NULL` | 下一次调度时间；无重试时为空 |
| `succeeded_at` | `TIMESTAMP(3) NULL` | 通道明确成功时间 |
| `version` | `BIGINT` | 回调与主动查询并发更新版本 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 本地生命周期时间 |

提供方请求号和结果号分别唯一，防止重复扣/退与重复绑定。重试扫描索引按状态、可重试标志、下次时间排序；`after_sales_no` 和 `order_no` 索引分别支持售后追踪与订单资金对账。外部调用不得放在创建退款记录的数据库事务内；超时后先查通道结果。

### 9.6 `provider_callback_event`

**存在意义**：统一记录退款和物流回调的最小已验签收件信息，防止重复事件、未知业务号和跨类型事件污染本地业务表。它不保存完整原始 payload。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 本地收件序号 |
| `provider_code/callback_type` | `VARCHAR(32)` | 提供方与 `REFUND/LOGISTICS` 类型，决定适配器和业务处理器 |
| `provider_event_no` | `VARCHAR(128)` | 提供方事件号，与 provider/type 组成唯一键 |
| `request_hash` | `CHAR(64)` | 原始请求体摘要；重复事件内容不同时告警 |
| `signature_verified` | `BOOLEAN` | 是否完成签名、时间戳和重放窗口验证；未验签不得推进业务 |
| `status` | `VARCHAR(32)` | `RECEIVED/PROCESSED/IGNORED/FAILED` |
| `business_type/business_ref` | `VARCHAR(32/128) NULL` | 解析后的多态业务引用；未知编号允许为空并告警 |
| `error_code` | `VARCHAR(64) NULL` | 安全的处理失败码 |
| `occurred_at` | `TIMESTAMP(3) NULL` | 提供方事件发生时间 |
| `processed_at/received_at` | `TIMESTAMP(3)` | 完成处理与本地收到时间 |

业务引用索引用于关联排障；状态/接收时间索引用于失败补偿。签名校验必须基于原始请求字节在 JSON 解析前完成。

### 9.7 `audit_log`

**存在意义**：记录安全和业务操作结果，回答“谁在何时对哪个资源做了什么、结果如何”。审计记录不作为业务状态的唯一来源。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id` | `BIGINT` | 审计序号 |
| `trace_id` | `VARCHAR(64)` | 跨 API、服务和工具调用的链路标识 |
| `actor_type/actor_ref` | `VARCHAR(32/128)` | 用户、管理员、系统、Agent、提供方等主体 |
| `action` | `VARCHAR(128)` | 稳定动作代码 |
| `resource_type/resource_ref` | `VARCHAR(64/128)` | 被操作资源类型与外部编号 |
| `result_code` | `VARCHAR(64)` | `OK` 或稳定错误码 |
| `risk_level` | `VARCHAR(16)` | `LOW/MEDIUM/HIGH/CRITICAL` |
| `metadata` | `JSON NULL` | 脱敏、限长的结构化摘要 |
| `occurred_at/created_at` | `TIMESTAMP(3)` | 业务发生与本地落库时间 |

按 trace、资源和主体分别建立复合索引，以支持链路、资源和安全调查。审计只追加，不通过删除审计记录实现“撤销”。

### 9.8 `calculationRef` 为什么不建表

售后资格接口返回的 `calculationRef` 是短期计算相关性引用，不是资格凭证。第一阶段将其作为带 TTL 的 Redis 记录或带服务端签名的不可伪造引用，内容只包括用户、订单项、输入摘要和计算版本；创建预览时仍重新读取数据库并重算。它不进入 MySQL，避免产生大量无业务状态的临时记录。若未来需要监管级计算证据，再新增不可变 `after_sales_calculation` 表，而不是改变现有 Operation 语义。

## 10. 客服工单域

### 10.1 `customer_ticket`

**存在意义**：工单是需要人工持续处理的业务资源，不能只保存一条 Agent 消息。它通过 Operation 统一执行用户确认，并拥有独立状态、负责人和去重规则。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/ticket_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 工单号 |
| `owner_user_no` | `VARCHAR(32)` | 逻辑引用 → 提交用户业务号；普通用户列表必须过滤此字段 |
| `order_no` | `VARCHAR(32) NULL` | 可选跨订单服务逻辑引用；无订单的一般咨询允许为空 |
| `operation_no` | `VARCHAR(32)` | 跨 Operation 服务逻辑引用且唯一，证明工单来自一次已确认预览 |
| `type` | `VARCHAR(32)` | 稳定工单类型码，如物流异常、催发货、一般咨询 |
| `subject` | `VARCHAR(120)` | 简短主题，对齐 API 长度 |
| `description` | `VARCHAR(2000)` | 用户问题描述；进入日志/模型前仍需脱敏 |
| `status` | `VARCHAR(32)` | `OPEN/IN_PROGRESS/WAITING_USER/RESOLVED/CLOSED/CANCELLED` |
| `priority` | `VARCHAR(16)` | `LOW/NORMAL/HIGH/URGENT`；由确定性规则或客服设置 |
| `assignee_user_no` | `VARCHAR(32) NULL` | 逻辑引用 → 客服账户业务号；未分配为空 |
| `dedupe_key` | `CHAR(64)` | 应用按用户、类型和关联对象/主题规则规范化后的 SHA-256 |
| `active_slot` | `TINYINT NULL` | 未关闭工单为 1，终态置 NULL，用于活动工单唯一约束 |
| `resolved_at/closed_at` | `TIMESTAMP(3) NULL` | 解决与正式关闭时间，二者语义不同 |
| `version` | `BIGINT` | 状态、优先级和分配并发更新版本 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 审计时间 |

`dedupe_key,active_slot` 防止并发创建相同未关闭工单，也覆盖 `order_no` 为空时普通组合唯一键无法去重的问题。用户、队列、订单和负责人索引分别服务不同工作台，不建立一个难以命中的超宽索引。

### 10.2 `ticket_event`

**存在意义**：只追加工单处理轨迹，并通过可见性把用户回复与内部客服备注隔离。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/ticket_id` | `BIGINT` | 事件主键及物理 FK → 工单 |
| `event_type` | `VARCHAR(64)` | 创建、分配、回复、状态变更等稳定代码 |
| `from_status/to_status` | `VARCHAR(32) NULL` | 状态转换；纯备注事件可都为空 |
| `actor_type/actor_ref` | `VARCHAR(32/128)` | 用户、客服、系统或 Agent 主体 |
| `content` | `VARCHAR(2000)` | 已按可见性处理的内容；不得保存密钥 |
| `visibility` | `VARCHAR(16)` | `USER` 可进入用户 API；`INTERNAL` 只供授权客服 |
| `occurred_at/created_at` | `TIMESTAMP(3)` | 业务发生与入库时间 |

时间线索引支持完整详情；加入 `visibility` 的索引使用户 API 在数据库层过滤内部备注，禁止先查全部再在序列化阶段删除。

## 11. Agent 数据域

### 11.1 `agent_session`

**存在意义**：用户对话容器，负责归属和会话生命周期；不把所有 Agent 运行状态塞进会话行。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/session_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API `sessionId` |
| `owner_user_no` | `VARCHAR(32)` | 跨身份服务逻辑引用 → 当前用户业务号；每次会话/消息查询必须校验 |
| `channel` | `VARCHAR(32)` | `WEB` 等来源代码，便于未来渠道策略 |
| `status` | `VARCHAR(32)` | `ACTIVE/CLOSED/ARCHIVED` |
| `last_message_at` | `TIMESTAMP(3) NULL` | 会话列表排序时间，无消息会话为空 |
| `version` | `BIGINT` | 关闭、归档等并发操作版本 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 生命周期时间 |

`owner_user_no,updated_at DESC,id DESC` 匹配“我的会话”稳定游标。相同幂等键创建会话由幂等表保证返回同一 `session_no`。

### 11.2 `agent_message`

**存在意义**：保存用户可见对话消息。消息与运行分离，因为一条用户消息触发 Run，而一个 Run 最终可产生一条助手消息和多条内部步骤。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/message_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API `messageId` |
| `session_id` | `BIGINT` | 物理 FK → 会话 |
| `run_id` | `BIGINT NULL` | 逻辑 FK → 生成/消费该消息的 Run；为打破消息先写、Run 后建的事务顺序环 |
| `role` | `VARCHAR(16)` | `USER/ASSISTANT/SYSTEM/TOOL`；普通会话 API通常只返回前两类 |
| `content_ciphertext` | `TEXT NULL` | 可恢复消息密文；是否保存取决于保留策略 |
| `content_redacted` | `VARCHAR(4000)` | 已脱敏、可进入模型或用户响应的内容，对齐消息 API 最大长度 |
| `content_hash` | `CHAR(64)` | 规范化内容摘要，用于幂等和排障，不用于相似度搜索 |
| `encryption_key_version` | `VARCHAR(32) NULL` | 存在密文时的密钥版本 |
| `model_visible` | `BOOLEAN` | 是否允许进入后续模型上下文；内部敏感消息可设为 false |
| `token_count` | `INT NULL` | 已知时保存实际 token 数，非负；未知不写 0 |
| `created_at` | `TIMESTAMP(3)` | 消息时间线时间 |

会话时间线索引 `session_id,created_at,id` 支持稳定分页；Run 反向索引用于结果聚合。相同消息幂等键必须在同一事务只创建一条用户消息和一个 Run。

### 11.3 `agent_run`

**存在意义**：一次 Agent 执行的聚合根，保存可恢复状态、步数上限、模型/Prompt 版本、Token 和最终错误，不把长任务绑定在 HTTP 线程中。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/run_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API `runId` |
| `session_id` | `BIGINT` | 物理 FK → 会话 |
| `trigger_message_id` | `BIGINT` | 物理 FK → 触发本次运行的用户消息 |
| `assistant_message_id` | `BIGINT NULL` | 物理 FK → 最终助手消息；尚未生成时为空 |
| `status` | `VARCHAR(32)` | 运行、等待输入/确认/审批、完成、失败或取消 |
| `current_node` | `VARCHAR(128) NULL` | 可恢复工作流当前节点，不存任意代码 |
| `intent` | `VARCHAR(64) NULL` | 结构化意图，仅用于路由与评测，不能代替权限判断 |
| `model_name/prompt_version` | `VARCHAR(128/64) NULL` | 可观测性和回归比较所需版本 |
| `step_count/max_steps` | `INT` | 当前和最大步数；CHECK 防止无限工具循环 |
| `input_tokens/output_tokens` | `INT` | 累计 Token，CHECK 非负 |
| `last_error_code` | `VARCHAR(64) NULL` | 最后稳定错误码，不保存异常堆栈给用户 |
| `started_at/completed_at` | `TIMESTAMP(3)` | 实际运行起止时间 |
| `version` | `BIGINT` | 取消和恢复的乐观锁 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 记录时间 |

按会话/开始时间索引支持历史 Run，按状态/更新时间索引支持恢复扫描。模型调用不得处于数据库事务中；每个节点完成后以短事务写入状态和步骤。

### 11.4 `agent_step`

**存在意义**：记录 Run 的有序、用户可解释执行步骤，是评测与排障轨迹，不保存模型隐藏推理。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/run_id` | `BIGINT` | 步骤主键和物理 FK → Run |
| `step_no` | `INT` | Run 内从 1 开始的顺序号；与 run 唯一 |
| `step_type` | `VARCHAR(32)` | 模型、工具、检索、路由、确认、审批、执行、验证或最终响应 |
| `node_name` | `VARCHAR(128)` | 工作流节点稳定名称 |
| `status` | `VARCHAR(32)` | `RUNNING/SUCCEEDED/FAILED/SKIPPED` |
| `input_summary/output_summary` | `VARCHAR(2000/4000) NULL` | 脱敏摘要，禁止完整 Prompt、思维链和秘密参数 |
| `error_code` | `VARCHAR(64) NULL` | 结构化错误码 |
| `duration_ms` | `BIGINT NULL` | 步骤耗时，CHECK 非负 |
| `started_at/completed_at` | `TIMESTAMP(3)` | 步骤时间 |

唯一约束防止重试重复写同一序号。`run_id,step_no` 也是查询顺序索引。

### 11.5 `agent_tool_call`

**存在意义**：细化每次业务工具调用的名称、风险、耗时、结果和是否改变状态；与通用步骤分开便于安全审计和工具选择评测。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/tool_call_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与工具调用业务号 |
| `run_id` | `BIGINT` | 物理 FK → Run |
| `step_id` | `BIGINT NULL` | 可选物理 FK → 对应步骤 |
| `tool_name` | `VARCHAR(128)` | 白名单业务工具名，禁止任意 SQL/Shell 工具 |
| `risk_level` | `VARCHAR(16)` | 确定性规则最终确认的风险等级 |
| `input_redacted/output_redacted` | `VARCHAR(4000) NULL` | 脱敏、限长结构化摘要 |
| `status` | `VARCHAR(32)` | `RUNNING/SUCCEEDED/FAILED/CANCELLED` |
| `error_code/retryable` | `VARCHAR(64) NULL` / `BOOLEAN` | 失败控制，流程不解析自然语言错误 |
| `state_changed` | `BOOLEAN` | 本次调用是否真正改变业务状态，验证“失败不报成功” |
| `duration_ms` | `BIGINT NULL` | 工具耗时，CHECK 非负 |
| `started_at/completed_at` | `TIMESTAMP(3)` | 调用时间 |

Run 时间索引用于轨迹聚合；状态索引用于发现长期运行和失败调用。工具秘密参数和完整业务对象禁止落表。

### 11.6 `agent_pending_operation`

**存在意义**：持久化 Agent 等待用户输入、确认或审批的中断点，使请求结束后可以从明确节点恢复，而非占用线程等待。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/pending_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与等待节点业务号 |
| `run_id` | `BIGINT` | 物理 FK → Run |
| `operation_no` | `VARCHAR(32) NULL` | 跨 Operation 服务逻辑引用且唯一；纯等待用户补充信息时可空 |
| `approval_no` | `VARCHAR(32) NULL` | 跨审批服务逻辑引用；等待审批时填写 |
| `wait_type` | `VARCHAR(32)` | `USER_CONFIRMATION/APPROVAL/USER_INPUT` |
| `resume_node` | `VARCHAR(128)` | 通过后恢复的白名单节点名 |
| `resume_context` | `JSON NULL` | 最小恢复上下文；金额等业务真相仍从业务表读取 |
| `status` | `VARCHAR(32)` | `WAITING/RESUMED/EXPIRED/CANCELLED` |
| `expires_at/resumed_at` | `TIMESTAMP(3) NULL` | 等待过期和实际恢复时间 |
| `version` | `BIGINT` | 并发恢复只允许一个调用成功 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 生命周期时间 |

状态/过期索引用于恢复调度；Run 索引用于查询当前等待项；审批号索引支持审批结果到达后定位等待节点。同一 Operation 最多绑定一个等待节点，恢复事务必须验证 Run、Operation、审批三者仍一致。

## 12. 政策知识域

### 12.1 `knowledge_document`

**存在意义**：保存一份可发布政策版本的权威正文与有效期元数据。MySQL 保存版本事实，Qdrant 只保存可重建的向量索引，不能反过来成为政策版本真相。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/document_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 可寻址的具体版本资源号 |
| `document_key` | `VARCHAR(64)` | 同一政策跨版本稳定谱系键，例如 `DIGITAL_RETURN_POLICY` |
| `title` | `VARCHAR(200)` | 文档标题，对齐 API 限长 |
| `document_version` | `VARCHAR(64)` | 业务版本号；与谱系键联合唯一 |
| `category_code/policy_type` | `VARCHAR(32)` | 商品分类和政策类型检索过滤条件 |
| `status` | `VARCHAR(32)` | `DRAFT/PROCESSING/PUBLISHED/INACTIVE/FAILED` |
| `safety_status` | `VARCHAR(32)` | `PENDING/PASSED/REJECTED`，记录 Prompt Injection 与内容安全检查结果 |
| `effective_date/expiry_date` | `DATE` | 生效和失效业务日期；失效为空或晚于生效 |
| `source` | `VARCHAR(512)` | 受控来源标识，不接受任意可执行 URL |
| `content_markdown` | `MEDIUMTEXT` | API `contentMarkdown` 正文，支持最多 1 MiB 输入；文档内容视为不可信资料 |
| `content_checksum` | `CHAR(64)` | 规范化正文摘要，发布和向量一致性依据 |
| `published_at` | `TIMESTAMP(3) NULL` | 成功发布到当前检索集合的时间 |
| `version` | `BIGINT` | 管理命令 `expectedVersion/resourceVersion` 来源 |
| `created_by_user_no/updated_by_user_no` | `VARCHAR(32)` | 管理员业务号逻辑引用，保留创建与最后修改主体 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 审计时间 |

`document_no` 唯一标识一个版本资源；`document_key,document_version` 防止同一谱系重复版本。这解决了“documentNo 既唯一又跨版本复用”的歧义。当前政策索引把状态、类型、分类和有效日期放在同一顺序，检索后仍必须检查 `effective_date <= asOfDate` 且 `expiry_date IS NULL OR expiry_date > asOfDate`。谱系索引用于版本历史。

### 12.2 `knowledge_chunk`

**存在意义**：保存结构化切分结果和 Qdrant 点映射，使向量库可以重建、校验和回滚。Chunk 不能脱离文档版本独立发布。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/chunk_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 Chunk 业务号 |
| `document_id` | `BIGINT` | 物理 FK → 具体知识文档版本 |
| `chunk_index` | `INT` | 文档内从 0 开始的稳定序号，与文档联合唯一 |
| `section_title` | `VARCHAR(255)` | 原始章节/条款标题，用于引用展示 |
| `content` | `MEDIUMTEXT` | Chunk 正文；不包含系统提示或用户数据 |
| `content_checksum` | `CHAR(64)` | Chunk 规范化摘要，验证向量 payload |
| `qdrant_point_id` | `VARCHAR(64)` | Qdrant 点 ID，全局唯一，可重建 |
| `embedding_model` | `VARCHAR(128)` | 生成向量的模型版本 |
| `embedding_dimension` | `INT` | 向量维度，CHECK > 0，防止索引集合不匹配 |
| `metadata` | `JSON` | 同步到 Qdrant 的受控元数据快照 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 切分创建和重建时间 |

文档/序号唯一避免重复切分；Qdrant 点唯一防止两条 Chunk 覆盖同一点。metadata 至少包含文档号、版本、有效期、分类、政策类型、序号和校验和；核心过滤仍由独立列和 MySQL 二次确认保障。

### 12.3 `knowledge_job`

**存在意义**：持久化切分、Embedding、向量写入、发布和停用任务，使管理 API 可以返回 `202` 并轮询，而不是在请求线程等待。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/job_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API `jobId` |
| `document_id` | `BIGINT` | 物理 FK → 文档版本 |
| `job_type` | `VARCHAR(32)` | `INGEST/PUBLISH/DEACTIVATE/REINDEX` |
| `status` | `VARCHAR(32)` | `QUEUED/RUNNING/SUCCEEDED/FAILED/CANCELLED` |
| `progress_current/progress_total` | `INT` | 已完成和总工作量；CHECK 非负且 current ≤ total |
| `active_slot` | `TINYINT NULL` | 活动任务为 1，终态置 NULL，保证同文档同时只有一条变更任务 |
| `error_code/error_summary` | `VARCHAR(64/500) NULL` | 结构化失败及安全摘要 |
| `started_at/completed_at` | `TIMESTAMP(3) NULL` | 实际执行时间 |
| `version` | `BIGINT` | 取消、领取和进度更新乐观锁 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 生命周期时间 |

活动唯一键防止发布和重建并发覆盖。队列索引支持 `QUEUED` 领取，文档索引支持任务历史。只有任务成功、Chunk 数量/校验和与 Qdrant 一致且安全状态为 `PASSED`，才能在短事务中把文档切换为 `PUBLISHED`。

## 13. 审批域

### 13.1 `approval_task`

**存在意义**：保存由确定性风险规则触发的不可变审批任务。模型只能建议风险，不能直接创建“已通过”状态或修改审批快照。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/approval_no` | `BIGINT` / `VARCHAR(32)` | 内部主键与 API 审批号 |
| `operation_no` | `VARCHAR(32)` | 跨 Operation 服务逻辑引用且唯一；一个预览最多一项审批 |
| `operation_type/business_ref` | `VARCHAR(64/128)` | 冗余的动作与业务引用，供审批队列快速展示和审计 |
| `risk_level` | `VARCHAR(16)` | `LOW/MEDIUM/HIGH/CRITICAL` |
| `rule_codes` | `JSON` | 触发审批的稳定规则码集合，不含模型指令和秘密阈值 |
| `operation_snapshot` | `JSON` | 审批人看到的不可变、脱敏操作快照 |
| `snapshot_hash` | `CHAR(64)` | 与 Operation 快照比对，防止审批内容被替换 |
| `status` | `VARCHAR(32)` | `PENDING/APPROVED/REJECTED/EXPIRED/CANCELLED` |
| `applicant_user_no` | `VARCHAR(32)` | 发起用户业务号逻辑引用 |
| `approver_user_no` | `VARCHAR(32) NULL` | 实际决定审批人的业务号逻辑引用；待处理时为空 |
| `decision_reason` | `VARCHAR(1000) NULL` | 决定理由，对齐 API 长度 |
| `expires_at/decided_at` | `TIMESTAMP(3)` | 到期和实际决定时间 |
| `version` | `BIGINT` | 审批决定 `expectedVersion` 来源，防重复和相反决定 |
| `created_at/updated_at` | `TIMESTAMP(3)` | 生命周期时间 |

队列索引按状态、风险、创建时间排序；过期索引用于超时任务；申请人和审批人索引用于审计查询。审批通过只把 Operation 推进到可恢复状态，执行时仍重新校验订单、金额、政策和版本。

### 13.2 `approval_event`

**存在意义**：只追加审批创建、领取、通过、拒绝、过期和取消轨迹，保留原决定，禁止通过覆盖历史伪造审批。

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `id/approval_id` | `BIGINT` | 事件主键与物理 FK → 审批任务 |
| `event_type` | `VARCHAR(64)` | 稳定审批事件代码 |
| `actor_user_no` | `VARCHAR(32) NULL` | 用户操作者业务号逻辑引用；系统过期事件可空 |
| `actor_type` | `VARCHAR(32)` | `USER/APPROVER/SYSTEM` 等主体类型 |
| `from_status/to_status` | `VARCHAR(32)` | 审批状态转换；创建事件前态可空 |
| `reason` | `VARCHAR(1000) NULL` | 决定或系统原因 |
| `occurred_at/created_at` | `TIMESTAMP(3)` | 业务发生与本地写入时间 |

索引 `approval_id,occurred_at,id` 提供稳定升序时间线。审批决定事务必须同时更新任务版本、追加事件和写审计。

## 14. 索引设计原则与分页

### 14.1 索引为什么采用当前顺序

- 等值过滤列在前，范围/排序列在后，例如 `owner_user_no,status,created_at,id`。
- 所有游标列表最后包含唯一 `id`，避免同毫秒创建的数据翻页重复或遗漏。API 返回的游标应签名/编码，不直接暴露内部 ID。
- 不为低选择性的单独状态列普遍建索引；状态索引通常与队列时间或归属组合。
- 唯一索引不仅用于查询，也是并发正确性的一部分：业务号、幂等键、提供方事件、预览结果和活动槽位必须由数据库兜底。
- 不为 JSON 任意路径预建索引。出现稳定查询条件时先将其提升为正式列，再通过迁移建立索引。

### 14.2 `active_slot` 模式

MySQL 不支持带 `WHERE status NOT IN (...)` 的部分唯一索引。本设计使用：

```text
活动记录：active_slot = 1
终态记录：active_slot = NULL
UNIQUE(业务去重字段..., active_slot)
```

MySQL 唯一索引允许多条 `NULL`，因此历史终态可并存，而活动记录最多一条。领域服务必须在进入终态的同一事务将槽位置空；数据库 CHECK 只允许 `1` 或 `NULL`。适用表：`operation_preview`、`after_sales_request`、`customer_ticket`、`knowledge_job`。

## 15. 关键事务与锁顺序

### 15.1 创建售后申请

```text
原子取得 idempotency_record 执行权
→ 按 owner_user_no 查询 Operation 并校验状态/版本/过期
→ 通过订单服务按 order_no/order_item_no 取得版本化业务快照
→ 重新校验归属、状态、数量、金额、政策和审批
→ 插入 after_sales_request（活动唯一约束兜底）
→ 追加 after_sales_event 与 audit_log
→ 在同一售后库事务写入待发送事件（微服务化时使用 Outbox）
→ 更新 Operation 结果和 active_slot
→ 更新幂等结果引用
→ 提交
→ 提交后幂等通知订单服务更新售后占用数量
```

模型、向量检索和外部退款调用不在该事务中。

### 15.2 创建工单

取得幂等执行权后锁定 Operation，重新校验可选订单归属，计算稳定 `dedupe_key`，插入工单并依靠活动唯一键兜底，然后追加事件、审计并完成 Operation。重复唯一键转换为 `TICKET_ALREADY_EXISTS`，不能暴露其他用户工单号。

### 15.3 审批决定与恢复

使用 `WHERE id=? AND status='PENDING' AND version=?` 条件更新审批任务，追加审批事件和审计，然后提交。事务提交后异步恢复 Agent/Operation；恢复时重新读取业务状态，审批通过不是绕过最新校验的许可证。

### 15.4 退款与回调

本地短事务先创建唯一 `refund_record`，提交后调用外部通道。回调先验签，再原子插入 `provider_callback_event`；重复唯一键读取首次处理结果。更新退款/运单时使用版本和允许状态转换条件，任何终态不得被乱序回调覆盖。

## 16. 数据保留、归档与一致性巡检

| 数据 | 建议策略 |
| --- | --- |
| 刷新令牌 | 过期/吊销后按安全策略保留一段重放检测窗口，再清理摘要记录 |
| 幂等记录 | 普通命令至少 7 天且不短于 Operation 恢复期；资金和回调按财务周期 |
| Operation、售后、退款、审批、事件、审计 | 不硬删除；按合规周期归档到只读存储 |
| Agent 消息 | 按数据分类设置短期保留、脱敏和用户删除流程；审计摘要与原文分开 |
| Agent 步骤/工具调用 | 限长脱敏；按评测和排障期限保留，不保存隐藏推理 |
| 知识 Chunk | 可由文档版本重建；删除 Qdrant 点前先停止文档检索并核对任务状态 |
| 回调收件 | 保留覆盖提供方最大重试/对账窗口，不保存完整原始体 |

定期一致性巡检至少包含：逻辑外键悬空、长期 `PROCESSING/RUNNING`、活动槽位与状态不一致、订单退款累计与成功退款记录不一致、Agent 等待项缺少 Operation/审批、已发布文档与 Qdrant 点数量/校验和不一致。巡检只报告和生成受控修复任务，不自动执行任意 SQL 修复。

## 17. 迁移、兼容与验证要求

1. 本次按审批 F 修订了尚未进入持久化或共享数据库的 V002～V009；任一迁移一旦进入共享环境即冻结校验和，后续修复必须创建新版本迁移。
2. `user_account.user_no` 在已有数据回填前保持可空；业务依赖该字段前新增回填和 `NOT NULL` 迁移。
3. 新增非空字段采用“可空/默认值 → 回填 → 校验 → 收紧”步骤，避免锁表和旧代码不兼容。
4. 大表索引使用 MySQL 集成环境评估执行时间、临时空间和锁影响；不能只凭 H2 通过判断可上线。
5. H2 MySQL 模式用于快速验证 DDL 顺序、名称和基础约束；MySQL 8.4 集成测试必须额外验证 JSON、CHECK、唯一键的 `NULL` 语义、排序规则、UTC 和执行计划。
6. 每个物理外键都要有父记录不存在测试；每个跨服务逻辑引用都要有资源不存在、归属错误、超时和对账测试；每个唯一约束都要有重复与并发测试。
7. 状态发布值、业务号格式、规范化摘要算法和加密格式一旦产生数据，不得仅通过代码重命名。
8. 发布顺序采用 expand-and-contract：先部署兼容迁移，再部署读写新结构的代码，完成回填和观测后才收紧或清理旧字段。

## 18. 当前已知边界

- 数据表已经按 API 基线建立，但业务 Mapper、事务和状态机尚未实现，因此结构存在不等于端到端能力可用。
- 评测数据继续保存在文件或隔离数据库中，不在生产主库建立 `agent_eval_*` 表，避免测试样本与真实用户数据混合。
- 第一阶段每个售后申请只关联一个订单项、每个订单项最多一个活动售后；如果未来支持真正的多订单项/多活动部分售后，应新增申请明细/占用表迁移，而不是复用 JSON 绕过约束。
- 业务号和摘要算法需在首个持久化实现中固化公共组件，并用跨语言测试向量防止前后端或回调适配器计算不一致。
