# Database schema

数据库结构以 `database/migrations/` 中的 Flyway 迁移为准；迁移一旦进入持久化或共享环境即不可修改。本目录不保存第二份可执行建表 SQL，避免结构来源分叉。

- 完整设计、字段数据字典、物理/逻辑外键、索引理由、事务和保留策略见 [`docs/database.md`](../../docs/database.md)。
- 21 个保留物理外键的理由、拆微服务/分库分表注意事项及迁移步骤见 [`docs/foreign-key-evolution.md`](../../docs/foreign-key-evolution.md)。
- `V001`–`V009` 当前共创建 31 张目标表。
- MySQL 使用 InnoDB、`utf8mb4`、`utf8mb4_0900_ai_ci` 和 UTC；开发环境基线由 `docker-compose.yml` 显式配置。
- H2 MySQL 模式只做快速迁移兼容验证，不能替代 MySQL 8.4 的 JSON、CHECK、排序规则、NULL 唯一语义和执行计划测试。
