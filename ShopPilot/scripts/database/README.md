# Database scripts

Flyway 会在后端启动时自动执行 `database/migrations/` 中尚未应用的迁移。待需要独立运维迁移时，再在此增加只执行迁移、可验证退出状态的脚本。

