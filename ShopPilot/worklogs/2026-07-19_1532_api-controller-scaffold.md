# 工作记录：根据 API 文档建立 Controller 骨架

| 字段 | 内容 |
| --- | --- |
| 日期 | 2026-07-19 15:32（Asia/Shanghai） |
| 状态 | COMPLETED |
| 类型 | 功能 / 测试 / 文档 |

## 目标

- 根据 `docs/api.md` 建立 Controller 路由，仅完成请求校验、HTTP 状态映射及必要的应用层简单调用。
- 所有显式方法使用包含作者、创建日期、修改日期、方法作用和工作留痕的多行注释。
- 不伪造尚未实现的订单、退款、审批、Agent 或知识检索业务结果。

## 范围

- 覆盖认证、当前用户、元数据、商品、订单、物流、售后、Operation、工单、审批、知识、Agent 和外部回调入口。
- 增加最小应用 Facade、请求 DTO、统一 501 占位异常、请求参数异常处理和方法级授权处理。
- 不实现数据库仓储、JWT、业务规则、幂等持久化、Agent、RAG、审批恢复或外部提供方适配。

## 完成内容

- 新增 11 个 Controller，注册 39 个 HTTP 操作和 37 个唯一 URL。
- 新增 11 个模块应用 Facade；所有占位方法明确抛出 `FEATURE_NOT_IMPLEMENTED`，不返回模拟业务数据。
- Controller 完成 Bean Validation、幂等 Header、分页边界、创建/异步状态和管理端角色注解。
- 保持 `controller → application` 单向依赖，应用包不引用 Controller DTO。
- 外部回调保留原始请求体和多值 Header，等待提供方适配器先验签后处理。
- 增加请求校验 400、方法授权 403 和未实现能力 501 的统一异常映射。
- 增加路由、安全、校验和占位行为契约测试。
- 更新 API 文档和 README 的当前实现状态。
- 为显式方法和构造器增加统一多行工作留痕注释。

## 主要文件

- `backend/src/main/java/com/shoppilot/*/controller/`
- `backend/src/main/java/com/shoppilot/*/application/`
- `backend/src/main/java/com/shoppilot/common/error/GlobalExceptionHandler.java`
- `backend/src/main/java/com/shoppilot/common/exception/FeatureNotImplementedException.java`
- `backend/src/main/java/com/shoppilot/common/SecurityConfiguration.java`
- `backend/src/test/java/com/shoppilot/ApiControllerContractTest.java`
- `docs/api.md`
- `README.md`

## 验证结果

| 验证项 | 结果 | 说明 |
| --- | --- | --- |
| 后端编译 | 通过 | Java 17 编译 30 个主源码文件 |
| 后端测试 | 通过 | `./mvnw -pl backend test`，6 个测试全部通过 |
| Spring 上下文 | 通过 | Controller、Facade、安全配置和 Flyway V001 正常加载 |
| 路由契约 | 通过 | 39 个 HTTP 操作、37 个唯一 URL 均已注册 |
| 安全契约 | 通过 | 未认证订单请求为 401，普通用户访问审批端点为 403 |
| 参数契约 | 通过 | 缺少幂等键的售后预览请求返回 400 |
| 占位行为 | 通过 | 已建立但未实现的业务调用返回 501，不伪造成功 |
| 注释审计 | 通过 | 109 个显式方法/构造器均包含五项规定信息 |
| 分层审计 | 通过 | 应用包未反向导入 Controller |
| Git 差异检查 | 未执行 | 当前工作目录没有可用的 Git 元数据 |

## 关键决策

- 使用明确的 501 占位 Facade 保留可启动性，同时防止空 Controller 或模拟数据被误认为业务已完成。
- Request record 暂保留在 Controller，Controller 解包后向下调用，避免应用层反向依赖 Web DTO。
- 管理端使用方法级角色授权；测试发现授权异常曾被映射为 500，已增加独立 403 处理。
- 回调入口公开到签名适配边界，但当前不处理状态；具体提供方接入前必须实现验签和事件幂等。
- 39 个 HTTP 操作映射为 37 个唯一 URL，因为文档列表和消息集合分别复用 GET/POST 路径。

## 未完成或风险

- 应用 Facade 当前返回类型为 `Object` 且统一抛出 501；实现各纵向业务切片时应由 OpenAPI 生成或定义强类型响应 DTO。
- 当前仍使用临时 HTTP Basic；JWT 和可信 `CurrentUser` 尚未实现。
- Controller 存在不等于业务可用，生产发布前必须替换对应占位 Facade，并增加业务、数据库、并发和安全测试。
- 外部回调尚未实现签名校验，因此当前只可用于路由骨架验证，不能接入真实提供方。
