# 工作记录：复核数据库设计并更新迁移 SQL

| 字段 | 内容 |
| --- | --- |
| 日期 | 2026-07-19 19:41（Asia/Shanghai） |
| 状态 | COMPLETED |
| 类型 | 数据库设计 / SQL 迁移 / 文档 / 测试 |

## 目标

- 按 `docs/api.md` 最后复核数据库表设计，补齐会导致后续大规模返工的结构缺口。
- 将数据库文档完善为详细数据字典，解释每张表、每个字段、逻辑/物理外键、索引、引擎和事务设计。
- 在不修改历史 `V001` 的前提下新增可执行迁移，并分别在 H2 MySQL 模式和真实 MySQL 8.4 中验证。

## 范围

- 用户认证、商品订单、物流、Operation、售后退款、工单、Agent、知识库、审批、幂等、回调和审计数据域。
- Flyway `V002`–`V009`。
- MySQL 开发环境的 InnoDB、字符集、排序规则和 UTC 基线。
- 数据库结构自动化测试、README 和数据库目录说明。
- 不实现业务 Entity、Mapper、Repository、Service 或 Facade。
- 不创建生产数据、真实用户数据或业务 Seed。

## 完成内容

- 将数据库设计文档扩展为 18 节、866 行的数据字典，逐表说明存在意义、字段含义、约束、索引用途、API 映射、事务边界和保留策略。
- 明确物理外键只用于域内强父子关系，跨域、多态、外部和迁移环关系使用逻辑外键；列出主要逻辑外键及应用校验责任。
- 新增 `V002`–`V009`，与既有 `V001` 合计建立 31 张目标表。
- 为用户、角色和 refresh token 轮换建立结构；`user_no` 采用兼容已有数据的分步收紧策略。
- 建立商品、订单、订单项和加密地址快照；拆分订单总状态、支付状态和履约状态。
- 建立多包裹物流模型、分包数量映射和只追加轨迹，明确“已建运单”不等同于“运输中”。
- 统一 Operation 预览、确认挑战摘要、结果/失败结构、乐观锁和过期状态。
- 为售后、工单和知识任务增加 `active_slot` 数据库级活动唯一策略，防止并发重复创建。
- 补充 API 原设计缺口：知识文档正文、政策版本谱系、安全检查状态，以及退款/物流回调统一收件去重表。
- 分离售后批准与真实退款状态机，增加提供方请求号/结果号唯一约束和有界重试字段。
- 建立 Agent 可恢复运行、步骤、工具调用和等待节点；消息保存密文与脱敏内容，不保存隐藏推理。
- 将 MySQL 开发基线固定为 InnoDB、`utf8mb4`、`utf8mb4_0900_ai_ci` 和 UTC，并同步 JDBC 时区。
- 新增数据库结构测试，验证全部目标表、关键字段、活动唯一索引及域内物理外键。
- 更新 README 数据库进度和 `database/schema/README.md` 的结构来源说明。

## 主要文件

- `docs/database.md`
- `database/migrations/V002__extend_user_auth.sql`
- `database/migrations/V003__create_product_order_tables.sql`
- `database/migrations/V004__create_logistics_tables.sql`
- `database/migrations/V005__create_operation_aftersales_tables.sql`
- `database/migrations/V006__create_ticket_tables.sql`
- `database/migrations/V007__create_agent_tables.sql`
- `database/migrations/V008__create_knowledge_tables.sql`
- `database/migrations/V009__create_approval_tables.sql`
- `backend/src/test/java/com/shoppilot/DatabaseMigrationTest.java`
- `backend/src/main/resources/application.yml`
- `docker-compose.yml`
- `database/schema/README.md`
- `README.md`

## 验证结果

| 验证项 | 结果 | 说明 |
| --- | --- | --- |
| Flyway/H2 迁移 | 通过 | H2 MySQL 模式从空库依次应用 `V001`–`V009` |
| 后端自动化测试 | 通过 | `./mvnw test`：9 项测试全部通过 |
| 数据库结构测试 | 通过 | 验证 31 张目标表、关键字段、活动唯一索引和核心物理外键 |
| MySQL 8.4 SQL | 通过 | 临时无端口、无数据卷容器中顺序执行全部 9 个迁移 |
| MySQL 表基线 | 通过 | 31 张表全部为 InnoDB，统一 `utf8mb4_0900_ai_ci` |
| MySQL 时区 | 通过 | 全局与会话时区均为 `+00:00` |
| MySQL 约束 | 通过 | 识别 64 个 CHECK、26 个物理外键 |
| 活动唯一语义 | 通过 | 实测允许 2 条 `active_slot=NULL` 历史记录，第二条活动记录被唯一键阻止 |
| Docker Compose | 通过 | `docker compose config --quiet` 无错误 |
| 文档/脚本计数 | 通过 | 文档 866 行；迁移共 31 个 `CREATE TABLE` |
| Git 差异检查 | 未执行 | 当前工作目录没有可用的 Git 元数据 |

## 关键决策

- 不修改已存在的 `V001`；所有变化通过新迁移追加，避免破坏已部署环境的 Flyway 校验和。
- 使用 InnoDB 作为交易主库引擎；迁移文件不写 MySQL 专属表尾选项，数据库基线由部署配置统一，兼顾 H2 快速测试。
- 物理外键不使用级联删除；跨域关系使用逻辑外键和事务/巡检，既保护域内完整性又避免跨模块生命周期耦合。
- 使用 `active_slot=1/NULL` 模拟 MySQL 部分唯一索引，并通过真实 MySQL 验证 NULL 唯一语义。
- 知识文档用 `document_key` 表示跨版本谱系，`document_no` 表示一个具体可寻址版本，消除原设计的唯一性歧义。
- `calculationRef` 保持短期 Redis/签名引用，创建预览时必须重算；当前不为无业务状态的临时计算建立 MySQL 表。
- MySQL 验证使用临时容器且未挂载数据卷；验证结束后容器已停止并自动删除，未接触现有开发数据。

## 未完成或风险

- 31 张表当前是目标结构，业务 Entity、Mapper、事务、状态机和 MySQL Testcontainers 集成用例尚未实现。
- `user_account.user_no` 为兼容已有 V001 数据暂时可空；依赖该编号的业务上线前必须回填并通过新迁移收紧为 `NOT NULL`。
- H2 和本次临时 MySQL 已验证 DDL，但生产大表索引耗时、锁影响、容量和真实查询执行计划仍需在接近生产规模的数据集上评估。
- 真实加密组件、摘要规范化算法、业务号生成器、数据保留周期和归档介质仍需在对应实现阶段固化并增加测试向量。
