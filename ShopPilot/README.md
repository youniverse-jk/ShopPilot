# ShopPilot

### 安全、可靠、可追踪的电商业务 AI Agent

让模型理解和编排，让后端保证业务正确性，让工具受控执行，让数据库保存可靠状态。

![技术栈：Java 17、Spring Boot 3.5、Vue 3、TypeScript 5、MySQL 8.4；项目状态：工程底座建设中；许可证尚未选择](docs/assets/readme-tech-stack.svg)

[快速开始](#快速开始) · [本地部署](#分平台部署注意事项) · [当前进度](#当前进度) · [系统架构](#系统架构) · [架构演进](#架构演进路线) · [设计文档](#设计文档)

---

## 项目简介

ShopPilot 是一个面向电商订单、物流和售后场景的受控 AI Agent 实战项目。它不是让大模型直接修改业务数据的聊天机器人，而是探索如何在明确的权限、状态和审批边界内，让 Agent 安全地完成真实业务任务。

目标能力包括：

- 理解用户关于订单、物流、退款和售后的自然语言请求；
- 查询可信业务数据并检索当前有效的售后政策；
- 通过白名单业务工具生成操作预览；
- 在写操作前等待用户明确确认；
- 对确定性规则判定的高风险操作发起人工审批；
- 幂等地执行售后或工单操作，并验证最终状态；
- 持久化会话、工作流和中断节点，记录完整执行轨迹；
- 使用评测集验证工具选择、参数、安全边界和最终结果。

> **重要：** 当前仓库处于工程底座阶段。业务 API、Agent、RAG、确认和审批能力仍是设计目标；README 与 `docs/` 中的目标架构不代表对应功能已经实现。

## 核心闭环

所有受保护写操作都必须经过服务端校验，模型不能跳过其中任何一步：

```mermaid
flowchart LR
    U["用户请求"] --> I["意图理解"]
    I --> Q["查询业务事实 / 检索政策"]
    Q --> P["生成版本化预览"]
    P --> C{"用户确认"}
    C -->|取消或过期| X["安全结束"]
    C -->|已确认| R{"确定性风险规则"}
    R -->|需要审批| A["人工审批"]
    A -->|拒绝或过期| X
    A -->|通过| V["重新校验最新状态"]
    R -->|无需审批| V
    V --> E["幂等执行"]
    E --> K["结果验证与审计"]
```

安全边界：

- 用户身份只来自服务端认证上下文，不信任请求参数或模型输出中的 `userId`；
- 模型负责理解、规划和选择工具，不负责最终金额、权限和状态判断；
- Agent 只能调用具有业务语义的白名单工具，不能执行任意 SQL、Shell 或 URL；
- 确认、审批、幂等和关键工作流状态必须持久化，不能只保存在对话文本或缓存中；
- 审批通过后仍需重新校验业务状态，审批不是绕过业务规则的通行证。

## 当前进度

| 能力 | 状态 | 当前内容 |
| --- | :---: | --- |
| 工程与容器底座 | ✅ | Maven 多模块入口、前后端 Dockerfile、Docker Compose |
| 后端基础 | ✅ | Spring Boot、统一响应/异常、健康检查、临时 HTTP Basic 安全入口 |
| API Controller 骨架 | 🟡 | 39 个 HTTP 操作已注册并调用占位 Facade；业务未实现时明确返回 501 |
| Vue 业务前端 | 🟡 | 登录、订单/物流、售后确认、工单、政策查询、Agent 与管理端页面已对接 Controller；后端占位能力仍返回 501 |
| 基础设施 | ✅ | MySQL、Redis、Qdrant 本地开发环境 |
| 数据库迁移 | 🟡 | Flyway 已建立 `V001`–`V009` 共 31 张目标表；业务 Mapper、事务与 MySQL 集成用例尚待实现 |
| 确定性业务后端 | ⏳ | 用户、商品、订单、物流、售后、工单尚待实现 |
| Agent Tool Calling | ⏳ | 会话、工具循环、结构化输出与轨迹尚待实现 |
| RAG 政策检索 | ⏳ | 文档、Chunk、Embedding、过滤与引用尚待实现 |
| 确认与人工审批 | ⏳ | 操作预览、确认令牌、审批中断与恢复尚待实现 |
| Agent 评测 | ⏳ | 目录和占位脚本已建立，评测运行器尚未启用 |

图例：✅ 已具备 · 🟡 部分完成 · ⏳ 规划中

Spring AI 当前仅通过 BOM 管理依赖版本，尚未引入模型 Starter。确定性业务后端完成前，启动项目不需要模型 API Key。

## 界面预览

前端采用“受控业务工作台”视觉语言：深墨绿导航用于稳定业务定位，白色工作区承载真实数据，琥珀色只提示确认与风险节点。访客状态不会请求或展示模拟订单。

| 桌面端工作台 | 移动端工作台 |
| --- | --- |
| ![ShopPilot 桌面端工作台](worklogs/assets/2026-07-19_frontend-polish/dashboard-desktop.png) | ![ShopPilot 移动端工作台](worklogs/assets/2026-07-19_frontend-polish/dashboard-mobile.png) |

售后服务页使用明确的“填写申请 → 资格校验 → 操作预览 → 确认执行”步骤条，确保写操作流程始终可见。完整截图与视觉概念稿保存在 [`worklogs/assets/2026-07-19_frontend-polish/`](worklogs/assets/2026-07-19_frontend-polish/)。

## 系统架构

项目采用模块化单体作为第一阶段形态，先保证业务正确性和事务边界，再评估是否需要拆分服务。

```mermaid
flowchart TB
    Client["Vue Web"] --> API["Spring Boot API"]
    API --> Auth["认证与权限"]
    API --> Biz["订单 / 物流 / 售后 / 工单"]
    API --> Agent["Agent 工作流"]
    Agent --> Tools["业务语义工具"]
    Tools --> Biz
    Agent --> Knowledge["政策检索"]
    Agent --> Approval["确认与审批"]
    Biz --> MySQL[("MySQL")]
    Agent --> MySQL
    Approval --> MySQL
    API --> Redis[("Redis")]
    Knowledge --> Qdrant[("Qdrant")]
```

主要技术栈：

| 分层 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.5、Spring Security、MyBatis、Flyway |
| Agent | Spring AI 1.1 BOM，模型接入尚未启用 |
| 前端 | Vue 3、TypeScript、Vite、Element Plus、Axios |
| 数据 | MySQL 8.4、Redis 8、Qdrant 1.15 |
| 工程 | Maven、npm、Docker、Docker Compose |

更完整的模块职责和依赖约束见[模块划分](docs/modules.md)与[系统架构](docs/architecture.md)。

## 架构演进路线

ShopPilot 当前选择**模块化单体**，不是把微服务复杂度提前带入工程，而是先稳定业务边界、状态机和安全规则。服务拆分应由数据规模、团队协作、故障隔离或独立扩缩容需求驱动。

```mermaid
flowchart LR
    M["阶段 1：模块化单体"] --> B["阶段 2：稳定模块契约"]
    B --> S["阶段 3：按业务边界拆服务"]
    S --> E["阶段 4：事件驱动与最终一致"]
    E --> D["阶段 5：按压力分库分表"]
```

| 演进阶段 | 重点工作 | 必须守住的边界 |
| --- | --- | --- |
| 模块化单体 | 完成确定性业务、状态机、权限、幂等和审计 | 禁止跨模块直接修改业务表；统一通过 Facade/Application Service |
| 稳定契约 | 固化 API、业务号、错误码、事件版本和数据归属 | 外部接口不暴露数据库自增 ID，不把模型输出当业务事实 |
| 服务拆分 | 优先拆身份、订单、物流、售后、退款、工单、Agent、知识和审批边界 | 每个服务拥有自己的数据；禁止跨服务数据库连接和跨库物理外键 |
| 事件驱动 | 引入 Outbox、幂等消费、重试、对账与补偿 | 不用消息投递成功代替业务结果验证，不依赖分布式两阶段提交 |
| 分库分表 | 根据容量、热点和查询模型选择分片键，建设异步查询投影 | 同一聚合尽量共置；全局唯一性、路由和跨分片查询必须显式设计 |

数据库已为此预留演进空间：跨服务引用使用不可变 `*_no` 业务编号；当前只保留 21 个服务内部物理外键，5 个跨服务外键已经移除。真正拆库时，应采用“扩展字段 → 回填 → 双读校验 → 切换写入 → 稳定观察 → 清理旧结构”的 expand-and-contract 流程，而不是直接搬表或修改已执行迁移。

> **说明：** 微服务、消息队列和分库分表是可选演进目标，不是当前阶段的启动依赖。详细边界、保留外键理由和逐步迁移方案见[外键与架构演进](docs/foreign-key-evolution.md)。

## 快速开始

### 选择运行方式

| 方式 | 适用场景 | 本机要求 | 启动命令 |
| --- | --- | --- | --- |
| 混合模式（推荐开发） | 需要断点、热更新和快速测试 | Docker Compose、Java 17；前端需要 Node.js | 基础设施使用 Docker，前后端在本机运行 |
| 全 Docker | 首次体验、Windows 或不想安装 Java/Node | Docker Desktop / Docker Engine + Compose v2 | `docker compose --profile app up -d --build` |
| 本地工具 + Docker 兜底 | macOS/Linux 未安装 Maven 或 Node.js | Docker | 仓库包装脚本自动使用 Maven/Node 容器 |

> **安全提醒：** 示例密码只能用于本地开发。启动前必须修改 `.env` 中的 `replace_me`，不要提交 `.env`、API Key、生产地址或真实业务数据。

### 1. 环境要求

推荐安装 Docker Compose v2。如果本机已有 Java、Maven 和 Node.js，也可以直接使用本地运行时：

| 工具 | 要求 | 说明 |
| --- | --- | --- |
| Docker | Docker Engine + Docker Compose v2 | 启动 MySQL、Redis、Qdrant 或完整应用栈；使用 `docker compose`，不是旧版 `docker-compose` |
| Java | 17 | 本地启动后端时需要 |
| Maven | 3.9+ | macOS/Linux 可选；`./mvnw` 在缺少 Maven 时使用容器。Windows 原生环境请安装 Maven |
| Node.js | `^20.19.0` 或 `>=22.12.0` | 本地运行前端时需要；macOS/Linux 包装脚本可使用 Node 22 容器 |

先确认关键工具可用：

```bash
docker --version
docker compose version
```

本地运行后端或前端时，再分别确认：

```bash
java -version
mvn -version
node --version
npm --version
```

### 2. 准备环境变量

macOS、Linux、WSL 或 Git Bash：

```bash
cp .env.example .env
```

Windows PowerShell：

```powershell
Copy-Item .env.example .env
```

至少替换 MySQL、Redis 和 JWT 的占位值。`JWT_SECRET` 应使用不少于 32 个随机字符；Agent 模块启用前，`OPENAI_API_KEY` 暂不使用，可保持占位值但不能填写真实密钥后提交。`.env` 只用于本地开发，不应提交到版本库。

### 3. 混合模式启动（推荐开发）

先启动 MySQL、Redis 和 Qdrant。

macOS、Linux、WSL 或 Git Bash：

```bash
./scripts/dev/start-infra.sh
```

Windows PowerShell：

```powershell
docker compose up -d mysql redis qdrant
docker compose ps
```

Compose 会自动读取 `.env`，但本机启动的 Java 进程不会。启动后端前，需要在当前终端加载相同配置。

macOS、Linux、WSL 或 Git Bash：

```bash
set -a
. ./.env
set +a
export MYSQL_URL="jdbc:mysql://localhost:${MYSQL_PORT}/${MYSQL_DATABASE}?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC"
```

Windows PowerShell：

```powershell
Get-Content .env |
  Where-Object { $_ -match '^[A-Za-z_][A-Za-z0-9_]*=' } |
  ForEach-Object {
    $pair = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($pair[0], $pair[1], 'Process')
  }
$env:MYSQL_URL = "jdbc:mysql://localhost:$($env:MYSQL_PORT)/$($env:MYSQL_DATABASE)?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC"
```

这些变量只对当前终端进程有效，另开终端时需要重新加载。然后启动后端。

macOS、Linux、WSL 或 Git Bash：

```bash
./mvnw -pl backend spring-boot:run
```

Windows PowerShell 原生环境（仓库当前未提供 `mvnw.cmd`）：

```powershell
mvn -pl backend spring-boot:run
```

Flyway 会在后端启动时自动执行尚未应用的数据库迁移。再另开一个终端启动前端。

macOS、Linux、WSL 或 Git Bash：

```bash
./scripts/dev/npmw install
./scripts/dev/npmw run dev
```

Windows PowerShell：

```powershell
Set-Location frontend
npm install
npm run dev
```

启动完成后可访问：

| 服务 | 地址 |
| --- | --- |
| 前端 | [http://localhost:5173](http://localhost:5173) |
| 后端健康检查 | [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health) |
| Qdrant 控制台 | [http://localhost:6333/dashboard](http://localhost:6333/dashboard) |

后端和基础设施端口可通过 `.env` 中的 `BACKEND_PORT`、`MYSQL_PORT`、`REDIS_PORT` 和 Qdrant 端口变量调整。`FRONTEND_PORT` 用于全 Docker 模式；本地 Vite 如需改端口，可执行 `npm run dev -- --port 5174`。

### 4. 全 Docker 启动

适用于 Windows、macOS 和 Linux，可一次构建并启动前端、后端及基础设施：

```bash
docker compose --profile app up -d --build
docker compose --profile app ps
```

此模式下，前端 Nginx 会将 `/api` 和 `/actuator` 请求代理到后端。

查看日志：

```bash
docker compose --profile app logs -f backend frontend
```

停止服务但保留开发数据：

```bash
docker compose --profile app down
```

> **数据安全：** 不要为了普通重启执行 `docker compose down -v`。`-v` 会删除 MySQL、Redis 和 Qdrant 数据卷，现有本地数据通常无法恢复。

### 5. 启动后检查

```bash
docker compose ps
curl http://localhost:8080/actuator/health
```

Windows PowerShell 也可以使用：

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

预期健康接口返回 `UP`。若后端没有启动，先检查 MySQL 和 Redis 是否健康、`.env` 密码是否一致，以及 3306、6379、6333、8080、5173 端口是否被占用。

## 分平台部署注意事项

### Windows

- 优先选择 Docker Desktop + WSL 2 后端，并确认 Docker Desktop 已启动；仅安装 Docker CLI 不会提供容器运行时。
- 推荐使用 PowerShell 的全 Docker 命令，或在 WSL 2 中使用仓库的 `.sh` 脚本。
- Windows 原生环境当前没有 `mvnw.cmd`；本地运行后端需要 Maven 3.9+，或者直接使用全 Docker 模式。
- 不要在 PowerShell 中直接执行 `./scripts/*.sh`；请使用对应的 `docker compose`/`npm` 命令，或进入 WSL/Git Bash。
- 如果仓库位于 Windows 文件系统而前端热更新较慢，可把项目放到 WSL 的 Linux 文件系统中。
- 端口占用可使用 `Get-NetTCPConnection -LocalPort 8080` 等命令排查；修改 `.env` 后需要重建或重启相关容器。

### macOS

- 使用 Docker Desktop，并确保为 Docker 分配足够内存；首次构建和拉取 MySQL/Qdrant 镜像可能需要较长时间。
- 仓库包装脚本会在没有 Maven/Node.js 时使用容器，并把项目目录挂载进去；Docker Desktop 必须允许访问当前工作目录。
- 如脚本失去执行权限，可执行 `chmod +x mvnw scripts/dev/*.sh`，不要给整个仓库开放宽泛权限。
- 如果 3306 被本机 MySQL 占用，在 `.env` 修改 `MYSQL_PORT`；容器内部仍使用 3306，无需修改 `MYSQL_URL` 的容器配置。

### Linux

- 需要 Docker Engine 和 Compose v2 插件；确认 `docker compose version` 可用。
- 当前用户必须有访问 Docker daemon 的权限。可选择 rootless Docker，或按发行版官方指南管理 `docker` 用户组；不要执行 `chmod 666 /var/run/docker.sock`。
- 仓库脚本需要可执行权限：`chmod +x mvnw scripts/dev/*.sh`。
- 使用防火墙或云主机时，不要把 MySQL、Redis、Qdrant 端口直接暴露到公网。生产环境应移除对应宿主机端口映射并使用私有网络。
- 如果启用了 SELinux，目录挂载失败时应按发行版和 Docker 官方方案设置标签，不要直接关闭 SELinux。

### Docker 通用注意事项

- `.env` 的变量替换发生在 Compose 解析阶段；修改密码后，已有持久化 MySQL 数据卷不会自动修改数据库内部账户密码。
- `docker compose restart` 不会重新构建镜像；代码或依赖变化后使用 `docker compose --profile app up -d --build`。
- MySQL 使用 UTC、InnoDB 和 `utf8mb4_0900_ai_ci`。不要用本地客户端默认字符集覆盖数据库基线。
- 基础设施数据保存在命名卷 `mysql_data`、`redis_data`、`qdrant_data`；停止容器不会删除数据卷。
- 初次启动需要拉取镜像和下载依赖，请确保 Docker 能访问镜像仓库；生产部署应固定镜像摘要并使用受控镜像仓库。
- 当前 Compose 面向单机开发，不包含 TLS、反向代理证书、集中密钥管理、备份、监控和高可用配置，不能原样作为生产部署方案。

## 开发验证

运行后端测试：

```bash
./mvnw test
```

运行前端类型检查、测试和生产构建：

```bash
./scripts/dev/npmw install
./scripts/dev/npmw run typecheck
./scripts/dev/npmw run test
./scripts/dev/npmw run build
```

验证 Compose 配置：

```bash
docker compose config
```

评测脚本目前是占位入口，在 Agent 评测运行器实现前会明确退出且不产生虚假报告。

## 项目结构

```text
ShopPilot/
├── backend/              Spring Boot 后端
├── frontend/             Vue 单页应用
├── database/
│   ├── migrations/       Flyway 不可变迁移
│   ├── schema/           数据库结构辅助资料
│   └── seed/             非生产模拟数据
├── knowledge/            模拟政策、FAQ 与知识样例
├── evals/                Agent 评测集、运行器与报告
├── docs/                 业务、架构、API、数据库与安全文档
├── worklogs/             按任务归档的开发工作记录
├── deploy/docker/        前后端应用镜像
├── scripts/              开发、数据库与评测脚本
├── docker-compose.yml    本地服务编排
├── pom.xml               Maven 父工程
└── .env.example          无真实密钥的环境变量模板
```

开发前请依次阅读 [SOUL.MD](SOUL.MD)、[SKILL.MD](SKILL.MD) 和 [AGENTS.MD](AGENTS.MD)。它们分别定义安全原则、开发流程和仓库约定。

## 设计文档

| 文档 | 内容 |
| --- | --- |
| [业务流程](docs/business-process.md) | 参与者、查询流程、售后状态机、异常补偿与审计 |
| [模块划分](docs/modules.md) | 模块职责、依赖边界、Facade 和分阶段范围 |
| [系统架构](docs/architecture.md) | 系统拓扑、数据归属、外部依赖与部署原则 |
| [REST API](docs/api.md) | API 契约、请求响应、错误码、确认和幂等规则 |
| [数据库设计](docs/database.md) | ER 模型、目标表、索引、事务和迁移规划 |
| [外键与架构演进](docs/foreign-key-evolution.md) | 21 个保留外键说明、微服务与分库分表迁移注意事项 |
| [Agent 工作流](docs/agent-workflow.md) | 节点、工具协议、中断恢复和安全降级 |
| [安全说明](docs/security.md) | 认证、敏感信息、工具与写操作安全边界 |
| [评测说明](docs/evals.md) | 评测范围和报告约定 |

## 开发路线

1. **确定性业务后端**：用户、商品、订单、物流、售后、工单和基础权限。
2. **单 Agent Tool Calling**：会话、工具循环、结构化输出、轨迹和写操作保护。
3. **RAG 政策检索**：文档版本、Chunk、Embedding、元数据过滤和引用。
4. **确认与审批**：版本化预览、确认令牌、确定性风险规则、审批中断与恢复。
5. **可观测性与评测**：Run/Step/Tool Call、Token、延迟、安全用例和对比报告。
6. **可选扩展**：仅在单 Agent 稳定后评估 MCP、多 Agent、消息队列和服务拆分。

详细完成条件见[模块划分](docs/modules.md)。阶段顺序不能用来弱化安全规则：审批能力尚未完成时，必须审批的高风险操作应保持阻断，而不是直接执行。

## 开发原则

```text
先阅读，再修改
先理解业务，再选择技术
模型负责编排，后端负责正确性
不信任请求中的身份，不让模型直接操作数据库
不绕过确认和审批，写操作必须幂等
关键状态必须持久化，测试结果必须真实
```

## 许可证

本项目尚未选择开源许可证。在许可证文件加入仓库前，默认保留全部权利。
