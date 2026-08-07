# 工作记录：README 快速开始与架构演进完善

| 字段 | 内容 |
| --- | --- |
| 日期 | 2026-07-19 20:59（Asia/Shanghai） |
| 状态 | COMPLETED |
| 类型 | 文档 |

## 目标

- 美化并完善 README 的快速开始内容。
- 提供 Windows、macOS、Linux 和 Docker 的可执行本地部署说明。
- 补充未来微服务、事件驱动和分库分表的架构演进说明。

## 范围

- 更新仓库根目录 `README.md`。
- 核对 `.env.example`、Docker Compose、Maven/Node 包装脚本和前后端实际配置。
- 不修改应用代码、数据库结构、容器编排或依赖版本。

## 完成内容

- 重构快速开始为混合开发、全 Docker 和容器兜底三种运行方式，并标明推荐场景和本机依赖。
- 增加环境检查、环境变量准备、基础设施启动、后端/前端启动、健康检查、日志和安全停止命令。
- 明确本机 Java 进程不会自动读取 Compose `.env`，补充 shell 和 PowerShell 的当前进程变量加载方式。
- 增加 Windows、macOS、Linux 和 Docker 通用注意事项，覆盖脚本兼容、Docker 权限、端口冲突、数据卷、密码变更、SELinux 和生产暴露风险。
- 增加模块化单体到稳定契约、微服务、事件驱动和分库分表的演进图及约束表。
- 关联现有外键演进文档，说明 21 个服务内物理外键和 5 个已取消跨服务外键的设计基线。
- 修复 README 顶部 HTML 居中容器未闭合的问题，避免后续正文错误居中。

## 主要文件

- `README.md`
- `worklogs/2026-07-19_2059_readme-quick-start-evolution.md`

## 验证结果

| 验证项 | 结果 | 说明 |
| --- | --- | --- |
| 编译/构建 | 未执行 | 仅修改 Markdown 文档，未修改应用代码或构建配置 |
| 自动化测试 | 未执行 | 本次不涉及运行时代码 |
| Compose 配置 | 通过 | `docker compose --env-file .env.example config --quiet` 返回成功 |
| 脚本语法 | 通过 | `sh -n` 检查 `mvnw`、`npmw` 和基础设施启动脚本通过 |
| Markdown 静态检查 | 通过 | 代码围栏数量为偶数、无行尾空白、README 引用的本地规则和设计文档均存在 |

## 关键决策

- 全 Docker 是 Windows 和首次体验的最短路径；混合模式是需要断点与热更新时的推荐路径。
- Windows 原生环境不宣称支持不存在的 `mvnw.cmd`，明确要求本地 Maven、WSL 或全 Docker。
- README 明确区分 Compose 自动读取 `.env` 与本地 Java 进程环境，避免数据库密码修改后本地后端连接失败。
- 架构演进继续坚持先稳定模块边界，再按实际压力拆服务；不把微服务和消息队列设为当前启动依赖。
- 普通停止只使用 `docker compose down`，显式警告 `down -v` 会删除本地持久化数据。

## 未完成或风险

- README 中的 PowerShell 命令已按 PowerShell 语法编写，但当前 macOS 环境未安装 PowerShell，未进行真实 Windows 执行验证。
- 当前 Compose 是单机开发配置，仍不包含生产所需的 TLS、密钥管理、备份、监控和高可用能力；README 已明确提示不得直接用于生产。
