# 工作记录：物理外键与分布式架构演进调整

| 字段 | 内容 |
| --- | --- |
| 日期 | 2026-07-19 20:14（Asia/Shanghai） |
| 状态 | COMPLETED |
| 类型 | 文档 / 数据库 / 测试 / 架构 |

## 目标

- 按用户批准的 A、D、F 方案重新划定物理外键边界。
- 保留 21 个服务内部强关系物理外键，移除 5 个未来跨服务物理外键。
- 将跨服务内部自增主键引用改为稳定业务编号。
- 独立记录保留原因、微服务与分库分表注意事项和未来修改步骤。

## 范围

- `database/migrations/V003`～`V009` 中的跨服务引用、约束和索引。
- 数据库设计、架构演进说明及相关文档导航。
- 数据库迁移结构测试。
- 不实现业务 Mapper、Service、事件总线或真实微服务拆分。

## 完成内容

- 物理外键由 26 个收敛为 21 个，仅保留身份、商品目录、订单、物流、售后事件、工单事件、Agent、知识和审批聚合内部关系。
- 移除售后—Operation、退款—售后、工单—Operation、Agent—Operation、审批—Operation 共 5 个跨服务物理外键。
- 跨服务字段统一改为 `owner_user_no`、`product_no`、`order_no`、`order_item_no`、`operation_no`、`after_sales_no`、`approval_no` 等 `VARCHAR(32)` 业务编号。
- 退款记录按独立退款服务设计，不再持有售后和订单服务内部主键。
- 保留以业务号建立的本地唯一约束、归属查询索引、退款对账索引和 Agent 审批恢复索引。
- 新增独立演进文档，逐项解释 21 个外键暂不修改的原因，并给出服务拆分、分片共置、Outbox、幂等、对账、双读和 expand-and-contract 方案。
- 数据库测试改为精确比较 21 个允许的外键集合，并检查核心跨服务业务号字段和旧字段缺失。

## 主要文件

- `docs/database.md`
- `docs/foreign-key-evolution.md`
- `database/migrations/V003__create_product_order_tables.sql`
- `database/migrations/V004__create_logistics_tables.sql`
- `database/migrations/V005__create_operation_aftersales_tables.sql`
- `database/migrations/V006__create_ticket_tables.sql`
- `database/migrations/V007__create_agent_tables.sql`
- `database/migrations/V008__create_knowledge_tables.sql`
- `database/migrations/V009__create_approval_tables.sql`
- `backend/src/test/java/com/shoppilot/DatabaseMigrationTest.java`
- `README.md`
- `database/schema/README.md`

## 验证结果

| 验证项 | 结果 | 说明 |
| --- | --- | --- |
| 编译/构建 | 通过 | `./mvnw -pl backend -Dtest=DatabaseMigrationTest test` 完成测试编译并返回 `BUILD SUCCESS` |
| 自动化测试 | 通过（核心变更） | H2 MySQL 模式成功执行 V001～V009；`DatabaseMigrationTest` 3/3 通过，验证 31 张表、跨服务字段和精确的 21 个外键集合 |
| 最终索引补充后复跑 | 未执行 | 增加两个单纯二级索引后再次申请 Docker 执行权限，自动审批通道异常拒绝；未绕过权限。新增语句已完成静态核对 |
| MySQL 8.4 集成验证 | 未执行 | 本次 Docker 检查/启动权限审批未成功；H2 不能替代 MySQL 的实际执行计划和线上建索引锁影响验证 |
| 静态检查 | 通过 | 统计迁移仍为 31 张表、21 条 `FOREIGN KEY`；旧跨服务字段未残留于迁移；修改文件无行尾空白 |

## 关键决策

- 物理外键以未来服务数据库边界为准，而不是以当前单体能否连接为准。
- 服务内部继续使用 `BIGINT` 主键和物理外键，跨服务只传播不可变业务号。
- 退款作为独立资金服务边界，依赖幂等请求、状态机、回调验签和财务对账，不依赖售后库外键。
- V002～V009 尚未进入持久化或共享环境，因此按批准 F 直接修订基线；以后进入共享环境后冻结迁移校验和。
- 分库分表优先保证同一聚合共置；不能共置时才移除对应物理外键，并同步建立应用校验、事件和孤儿巡检。

## 未完成或风险

- 业务实体、Mapper 和 Service 尚未实现；后续开发必须使用新的 `*_no` 字段，禁止重新引入跨域内部 ID。
- `user_account.user_no` 为兼容可能存在的 V001 数据仍允许为空；任何业务依赖该编号前必须完成回填并新增迁移收紧为 `NOT NULL`。
- 正式部署前仍需在 MySQL 8.4 临时实例执行全部迁移，并验证字符集、CHECK、唯一键 NULL 语义、21 个外键、二级索引和执行计划。
- 真正拆分微服务前需要实现 Outbox、消费幂等、事件版本、死信/人工处理和定期一致性对账；本文只提供数据库基线和推进方案。
