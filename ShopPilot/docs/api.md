# REST API 设计

## 1. 文档状态

本文是目标 API 契约。当前仓库已建立 `/api/v1` 与内部回调的 Controller 路由、请求校验、最小应用 Facade 调用、基础 `ApiResponse<T>` 和安全过滤链；确定性业务、持久化、JWT、Agent、RAG、审批及外部适配逻辑尚未实现。未完成的 Facade 明确返回 `501 FEATURE_NOT_IMPLEMENTED`，不得视为业务接口可用。

接口实现时以本文为设计基线，但每个新增接口仍需对应 Controller/Service/权限/迁移和测试，不能只更新文档。

### 1.1 契约成熟度

本文中的约定分为两类：

- **v1 基线**：URL、身份来源、响应 envelope、业务号、金额、时间、分页、错误、幂等、乐观锁和异步资源约定。实现前如需改变，必须同步评审前端、数据库和工作流影响；
- **业务草案**：商品展示字段、具体风险规则、政策内容和部分管理端能力。可在对应 Phase 实现前细化，但不得突破 v1 基线。

为避免文档和代码分叉，首个业务 Controller 开发时必须同时建立 `docs/openapi/shoppilot-v1.yaml`，并满足：

1. OpenAPI 3.1 文件是可执行接口 Schema 的唯一来源；本文保留业务语义和设计决策；
2. 请求/响应示例必须能通过 OpenAPI 校验；
3. 前端类型优先从 OpenAPI 生成，不手写重复 DTO；
4. CI 校验 OpenAPI 格式、破坏性变更和 Controller 契约测试；
5. 未实现端点标记为规划状态，不发布到生产 API 文档。

当前尚无业务 Controller，因此本次不创建会被误认为可调用接口的完整 OpenAPI 文件。

## 2. 通用约定

### 2.1 基础信息

| 项目 | 约定 |
| --- | --- |
| API 前缀 | `/api/v1` |
| 数据格式 | `application/json; charset=utf-8` |
| 时间格式 | ISO-8601，返回 UTC，例如 `2026-07-18T03:20:00.000Z` |
| 金额格式 | JSON 字符串，小数点后两位，例如 `"199.00"`，避免浮点误差 |
| 业务 ID | 对外返回不可枚举的字符串业务号；内部主键不直接暴露 |
| 认证 | `Authorization: Bearer <JWT>` |
| 幂等 | 写接口使用 `Idempotency-Key`，长度 16–128，限定当前用户和接口作用域 |
| 链路 | 接受/返回 `X-Trace-Id`；非法值由服务端替换 |
| 分页 | `pageSize` 默认 20、最大 100；优先游标 `cursor` |
| 语言 | 错误 `message` 和展示标签默认 `zh-CN`；业务分支只依赖稳定代码，不依赖文案 |
| 字符编码 | 所有文本按 Unicode 处理；长度限制以 Unicode code point 计，不以字节数计 |

请求 DTO 不接受 `userId`、`role`、`isAdmin`、`approvalPassed` 等可信字段。身份和权限必须从服务端认证上下文取得。

### 2.2 目标统一响应

成功：

```json
{
  "success": true,
  "code": "OK",
  "message": "success",
  "data": {},
  "traceId": "trace_01J...",
  "timestamp": "2026-07-18T03:20:00.000Z"
}
```

失败：

```json
{
  "success": false,
  "code": "ORDER_STATUS_CONFLICT",
  "message": "当前订单状态不允许申请该类型售后",
  "data": null,
  "details": {
    "currentStatus": "CANCELLED"
  },
  "traceId": "trace_01J...",
  "timestamp": "2026-07-18T03:20:00.000Z"
}
```

当前 `ApiResponse<T>` 尚无 `traceId` 和 `details`，实现业务 API 前应以向后兼容方式扩展。

除明确标记为“完整响应”的示例外，本文后续 JSON 均表示 envelope 中的 `data` 内容。所有业务接口实际响应都必须包裹统一 envelope；`204 No Content` 不使用 envelope，v1 暂不设计返回 `204` 的业务端点。

成功响应的 `code` 默认为 `OK`；异步受理可以使用更具体的 `OPERATION_ACCEPTED` 或 `RUN_ACCEPTED`，但客户端主要依据 HTTP 状态和 `data.status`。`message` 仅用于展示，不承载业务状态。

### 2.3 HTTP 状态码

| HTTP | 使用场景 |
| --- | --- |
| `200` | 查询或同步命令成功；命中首次幂等成功结果 |
| `201` | 资源首次创建成功 |
| `202` | 已受理但等待审批、外部执行或异步处理 |
| `400` | 参数、确认令牌或 Schema 不合法 |
| `401` | 未认证、JWT 失效 |
| `403` | 已认证但无角色权限；资源越权策略可统一为 404 |
| `404` | 资源不存在或对当前用户不可见 |
| `409` | 状态冲突、预览失效、幂等键冲突、重复申请 |
| `410` | 确认/审批已过期且不可恢复 |
| `422` | 语义合法但不符合售后资格或业务规则 |
| `429` | 限流 |
| `502/503/504` | 外部依赖失败、不可用或超时 |

同一错误码必须固定默认 HTTP 状态。只有经过文档评审的代理层降级场景可以改变 HTTP 状态，响应体中的业务错误码不得改变。

### 2.4 分页结构

```json
{
  "items": [],
  "nextCursor": "opaque_cursor_or_null",
  "hasMore": false
}
```

游标必须不透明并与当前用户、排序条件绑定，客户端不能通过修改游标枚举他人数据。

分页规则：

- 默认排序统一为 `createdAt DESC, <businessNo> DESC`，保证同时间记录顺序稳定；
- 游标编码最后一条记录的排序键、过滤摘要、主体摘要和版本，不包含明文用户 ID；
- `cursor` 与过滤或排序条件不匹配时返回 `400 CURSOR_INVALID`；
- 翻页期间新增或更新的数据可能出现在前页，客户端不得把游标分页当作一致性快照；
- v1 不同时支持页码和游标，避免两套分页语义长期并存。

### 2.5 字段与 Schema 约定

| 类型 | 约定 |
| --- | --- |
| 业务号 | 字符串，区分大小写，最大 32 字符；客户端不得解析前缀获得业务语义 |
| 金额 | `^[0-9]+\.[0-9]{2}$` 的非负字符串；退款等方向由字段语义表达，不使用负数 |
| 币种 | ISO 4217 三位大写代码，第一阶段仅接受 `CNY` |
| 日期 | `YYYY-MM-DD`，不带时区 |
| 时间 | UTC ISO-8601，固定毫秒精度，例如 `2026-07-18T03:20:00.000Z` |
| 枚举 | 响应使用大写下划线稳定代码；展示文案通过 metadata 或对应 label 字段取得 |
| 布尔值 | 只使用 JSON `true`/`false`，不使用 `0/1` 或字符串 |
| 数组 | 无元素时返回 `[]`，不返回 `null` |
| 可空字段 | Schema 明确允许时返回 `null`；稳定响应字段不因无值而随意省略 |
| 扩展字段 | 客户端必须忽略未知响应字段；服务端默认拒绝未知请求字段并返回 `VALIDATION_FAILED` |

请求中“字段缺省”和“字段值为 `null`”不是同一语义。除 Schema 明确声明 nullable 外，显式 `null`、空字符串和纯空白字符串均视为校验失败。v1 暂不提供通用 JSON Merge Patch；状态变化使用语义明确的命令端点。

标识字段命名固定如下，避免同一概念出现 `id`、`code`、`number` 多套名称：

| 类别 | 字段 |
| --- | --- |
| 业务单号 | `productNo`, `orderNo`, `orderItemNo`, `shipmentNo`, `afterSalesNo`, `ticketNo`, `approvalNo`, `documentNo` |
| 工作流标识 | `operationId`, `sessionId`, `messageId`, `runId`, `jobId` |
| 稳定字典代码 | `categoryCode`, `reasonCode`, `carrierCode`, `policyType` |

所有字段在 JSON 中使用 `lowerCamelCase`，URL 路径使用小写复数和连字符。数据库列名及内部 Java Entity 命名不能泄露到外部契约。

文本上限：`subject` 120、`description` 2000、Agent `content` 4000、政策搜索 `query` 500。默认 JSON 请求体最大 256 KiB；知识文档导入另行限制为 1 MiB。超限返回 `413 PAYLOAD_TOO_LARGE` 或字段级 `VALIDATION_FAILED`。

### 2.6 请求与响应 Header

| Header | 方向 | 规则 |
| --- | --- | --- |
| `Authorization` | 请求 | 除公开端点外必须为 `Bearer <JWT>` |
| `Accept` | 请求 | 业务 API 使用 `application/json`；不支持时返回 `406` |
| `Content-Type` | 请求 | 有 JSON body 时必须为 `application/json`；不支持时返回 `415` |
| `Idempotency-Key` | 请求 | 需要幂等的命令必填，16–128 个可打印 ASCII 字符，不允许前后空白 |
| `X-Trace-Id` | 双向 | 客户端可提供；服务端验证后使用或替换，并始终回传 |
| `Location` | 响应 | `201`/`202` 返回新资源或状态资源的相对 URL |
| `Retry-After` | 响应 | `202`、`429`、部分 `503` 返回建议重试秒数 |
| `Idempotency-Replayed` | 响应 | 命中首次已保存结果时返回 `true` |
| `Cache-Control` | 响应 | 认证、订单、售后、Agent 等敏感响应返回 `no-store` |

服务端不得把 `X-Forwarded-*` 视为可信来源，除非请求来自配置的反向代理。CORS 只允许配置的前端源、方法和 Header，不使用带凭据的通配源。

### 2.7 错误详情 Schema

`details` 只包含客户端可安全处理的结构化信息：

```json
{
  "violations": [
    {
      "field": "quantity",
      "code": "OUT_OF_RANGE",
      "message": "数量必须在 1 到可售后数量之间"
    }
  ],
  "reasonCodes": ["ORDER_STATUS_NOT_ELIGIBLE"],
  "currentStatus": "CANCELLED",
  "currentVersion": 3,
  "retryable": false,
  "retryAfterSeconds": null
}
```

未适用字段可省略。`violations.field` 使用请求 JSON 字段路径，例如 `items[0].quantity`；不得回显密码、Token、完整敏感文本、SQL、堆栈或内部主键。冲突类错误应尽可能返回安全的 `currentStatus`、`currentVersion` 或 `staleFields`，帮助客户端恢复。

### 2.8 版本与并发控制

所有可作为 v1 状态命令目标的资源响应统一返回 `resourceVersion`（从 0 开始的非负整数）。状态命令统一提交 `expectedVersion`：

- `previewVersion` 表示用户确认的不可变业务快照版本；
- `resourceVersion`/`expectedVersion` 防止并发确认、取消、审批或状态命令互相覆盖；
- 两者不可互相替代；
- 版本不匹配返回 `409 VERSION_CONFLICT` 和安全的当前版本；
- 服务端更新必须使用 `WHERE version = expectedVersion AND status = expectedStatus`，受影响行数不是 1 即失败。

v1 不同时引入 HTTP `ETag/If-Match`，避免与 body 版本形成两套并发协议。将来如引入，只能作为 `resourceVersion` 的等价传输方式。

### 2.9 异步资源约定

长任务不得保持 HTTP 线程等待。v1 使用两类可轮询资源：

- `Operation`：用户确认、审批和业务写入的受控操作；
- `AgentRun`：一次 Agent 工作流运行。

`202 Accepted` 必须同时返回：资源 ID、当前状态、`statusUrl`、`resourceVersion`，并设置 `Location` 和合理的 `Retry-After`。轮询终态后客户端停止请求；失败终态返回在资源内，不把后续 `GET` 固定变成 HTTP 失败。

异步状态查询不得依赖内存状态。服务重启后必须能从 MySQL 恢复；Redis 只能加速，不能作为唯一状态来源。

### 2.10 兼容与废弃策略

- `/api/v1` 内允许新增可选响应字段和新端点；删除/重命名字段、改变类型、收紧校验、改变默认排序或重解释错误码均视为破坏性变更；
- 新增枚举值可能破坏客户端穷举逻辑，必须经过兼容评审，并先让客户端支持 `UNKNOWN` 展示降级；
- 请求字段不能从可选直接改为必填；需要新输入时提供服务端默认值或发布新版本；
- 废弃字段至少经过一个明确迁移周期，并在文档、OpenAPI `deprecated` 和响应 `Deprecation`/`Sunset` Header 中标记；
- 客户端不得依赖 JSON 字段顺序、自然语言 `message`、业务号前缀或未文档化字段；
- 日期、金额、状态和错误码的已发布语义不得静默改变。

## 3. 端点与权限总览

角色代码：`USER`、`CUSTOMER_SERVICE`、`APPROVER`、`KNOWLEDGE_ADMIN`、`ADMIN`。`ADMIN` 不是绕过归属、确认、审批或审计的万能开关；每个管理端用例仍需显式授权。

| 资源组 | 主要端点 | 主体 | 幂等键 | 典型响应 |
| --- | --- | --- | :---: | --- |
| Auth | login、refresh、logout | 公开/已认证 | refresh、logout 必填 | `200` |
| Metadata | 售后/工单元数据 | `USER` | 否 | `200` |
| Products | 列表、详情 | `USER` | 否 | `200` |
| Orders | 我的订单、详情、物流 | `USER` | 否 | `200` |
| Eligibility | 售后资格计算 | `USER` | 否 | `200`/`422` |
| Preview | 售后/工单操作预览 | `USER` | 必填 | `201`/重放 `200` |
| Operations | 查询、确认、取消 | `USER` | 查询否，命令必填 | `200`/`202` |
| After-sales | 我的售后列表、详情 | `USER` | 否 | `200` |
| Tickets | 我的工单列表、详情 | `USER` | 否 | `200` |
| Approvals | 列表、详情、决定 | `APPROVER`/`ADMIN` | 决定必填 | `200`/`202` |
| Policy search | 当前政策检索 | `USER` | 否 | `200` |
| Knowledge admin | 文档创建、发布、停用、任务 | `KNOWLEDGE_ADMIN`/`ADMIN` | 写命令必填 | `201`/`202` |
| Agent | 会话、消息、run、取消 | `USER` | 创建/命令必填 | `201`/`202`/`200` |

权限在 Controller 入口和业务 Facade 内各校验一次。普通用户访问不存在或不属于自己的资源统一返回对应 `*_NOT_FOUND`；管理端只有在不会造成资源枚举风险时才区分 `403` 和 `404`。

### 3.1 资源动作与 DTO 边界

资源详情可返回 `allowedActions`，用于前端展示当前主体在当前版本下可能执行的动作。该字段只是界面提示，不是授权证明；命令执行时仍要重新校验身份、状态和版本。

- action 使用稳定大写代码，例如 `CONFIRM`、`CANCEL`、`APPROVE`、`REJECT`；
- action 只有在本文已有对应命令端点时才能返回，避免出现“按钮可见但无 API”；
- 客户端必须容忍未知 action 并忽略，不能自行从 status 推导越权动作；
- Summary DTO 不嵌套完整时间线或敏感详情；Detail DTO 可以扩展，但不能复用数据库 Entity；
- 创建/命令请求、Summary、Detail、Operation Result 分别建模，不使用一个包含大量 nullable 字段的万能 DTO。

## 4. 认证与当前用户

### 4.1 登录

`POST /api/v1/auth/login`

```json
{
  "username": "demo_user",
  "password": "user-supplied-secret"
}
```

响应 `200`：

```json
{
  "accessToken": "jwt-returned-once",
  "tokenType": "Bearer",
  "expiresInSeconds": 900,
  "refreshToken": "opaque-refresh-token",
  "refreshExpiresInSeconds": 2592000
}
```

要求：登录失败统一返回 `INVALID_CREDENTIALS`，不透露账户是否存在；限流；日志不记录密码或令牌。

### 4.2 刷新令牌

`POST /api/v1/auth/token/refresh`

Header：`Idempotency-Key`

```json
{
  "refreshToken": "opaque-refresh-token"
}
```

刷新令牌使用轮换策略；旧令牌重放时吊销对应令牌族。服务端应为同一幂等请求保存安全的轮换结果，避免客户端因响应丢失而立即触发重放告警；不得在普通日志中记录新旧令牌。

### 4.3 登出

`POST /api/v1/auth/logout`

Header：`Idempotency-Key`

```json
{
  "refreshToken": "opaque-refresh-token"
}
```

该端点吊销指定 refresh token 所属令牌族。需要“退出全部设备”时使用后续独立强认证端点，不给本端点增加可选安全语义。Access token 使用短 TTL；是否加入撤销列表由安全实现决定。

### 4.4 当前用户

`GET /api/v1/users/me`

```json
{
  "username": "demo_user",
  "displayName": "示例用户",
  "roles": ["USER"],
  "status": "ACTIVE"
}
```

不返回密码摘要、内部用户主键、完整手机号或完整地址。

### 4.5 JWT 与授权语义

Access token 至少包含 `iss`、`aud`、`sub`、`iat`、`exp`、`jti`；`sub` 使用不可枚举 `userNo`，不使用数据库自增主键或 username。服务端校验签名算法白名单、issuer、audience、过期时间和账户状态，不能只验证签名。

角色 claim 可用于入口快速拒绝，但审批、知识发布、高风险操作等权限必须读取可及时撤销的服务端授权状态。JWT 不携带地址、手机号、订单号或其他业务数据。服务端时钟统一 UTC，可配置极小的时钟偏差窗口并纳入认证测试。

## 5. 元数据 API

前端不硬编码售后原因、类型标签或工单类型。认证用户通过元数据端点获取当前可展示选项；业务服务仍会按具体订单重新校验，元数据不能证明资格。

- `GET /api/v1/metadata/after-sales`
- `GET /api/v1/metadata/tickets`

售后元数据示例：

```json
{
  "schemaVersion": 1,
  "afterSalesTypes": [
    {
      "code": "RETURN_AND_REFUND",
      "label": "退货退款",
      "requiresReturn": true
    }
  ],
  "reasonCodes": [
    {
      "code": "QUALITY_ISSUE",
      "label": "商品质量问题",
      "applicableTypes": ["REFUND_ONLY", "RETURN_AND_REFUND", "EXCHANGE"],
      "descriptionRequired": false
    }
  ]
}
```

`schemaVersion` 仅表示元数据文档版本，不是业务聚合的 `resourceVersion`。服务端可根据角色和开关隐藏尚未启用的选项。

## 6. 商品 API

### 6.1 商品列表

`GET /api/v1/products?categoryCode=DIGITAL&pageSize=20&cursor=...`

列表项至少返回 `productNo`、`name`、`categoryCode`、`salePrice`、`currency`、`status` 和可公开的缩略图 URL。第一阶段只返回 `ACTIVE` 商品；如管理端需要草稿列表，使用独立管理端接口，不给用户接口增加角色相关语义。

### 6.2 商品详情

`GET /api/v1/products/{productNo}`

商品响应包含展示信息、类目、价格、状态和售后类别代码，不直接返回内部政策/风控规则。媒体 URL 必须来自受信域名或对象存储签名服务，不接受数据库中的任意可执行 URL。

## 7. 订单 API

### 7.1 当前用户订单列表

`GET /api/v1/orders?status=DELIVERED&pageSize=20&cursor=...`

响应：

```json
{
  "items": [
    {
      "orderNo": "ORD202607180001",
      "status": "DELIVERED",
      "paymentStatus": "PAID",
      "fulfillmentStatus": "DELIVERED",
      "totalAmount": "299.00",
      "paidAmount": "279.00",
      "itemCount": 1,
      "createdAt": "2026-07-10T08:00:00.000Z"
    }
  ],
  "nextCursor": null,
  "hasMore": false
}
```

后端查询必须隐式附加当前用户归属条件。`pageSize > 100` 返回 `VALIDATION_FAILED`。

### 7.2 订单详情

`GET /api/v1/orders/{orderNo}`

```json
{
  "orderNo": "ORD202607180001",
  "status": "DELIVERED",
  "paymentStatus": "PAID",
  "fulfillmentStatus": "DELIVERED",
  "currency": "CNY",
  "goodsAmount": "299.00",
  "discountAmount": "20.00",
  "shippingAmount": "0.00",
  "paidAmount": "279.00",
  "items": [
    {
      "orderItemNo": "OI202607180001",
      "productNo": "P10001",
      "productName": "降噪耳机",
      "quantity": 1,
      "unitPrice": "299.00",
      "paidAmount": "279.00",
      "afterSalesAvailableQuantity": 1
    }
  ],
  "shippingAddress": {
    "recipient": "张*",
    "mobile": "138****0000",
    "region": "上海市 浦东新区",
    "detail": "已脱敏"
  },
  "createdAt": "2026-07-10T08:00:00.000Z"
}
```

普通用户访问不存在或他人订单统一返回 `ORDER_NOT_FOUND`，防止订单号枚举。

## 8. 物流 API

### 8.1 订单物流

`GET /api/v1/orders/{orderNo}/logistics`

```json
{
  "orderNo": "ORD202607180001",
  "shipments": [
    {
      "shipmentNo": "SHP202607180001",
      "carrierCode": "SF",
      "trackingNoMasked": "SF12****7890",
      "status": "IN_TRANSIT",
      "estimatedDeliveryAt": "2026-07-20T10:00:00.000Z",
      "orderItemNos": ["OI202607180001"],
      "events": [
        {
          "status": "IN_TRANSIT",
          "description": "快件运输中",
          "location": "上海转运中心",
          "occurredAt": "2026-07-18T02:10:00.000Z"
        },
        {
          "status": "PICKED_UP",
          "description": "快件已揽收",
          "location": "杭州",
          "occurredAt": "2026-07-17T06:00:00.000Z"
        }
      ]
    }
  ]
}
```

一个订单可能拆分为多个包裹，因此始终返回 `shipments[]`；无运单时返回 `200` 和空数组，订单不存在或越权才返回 `ORDER_NOT_FOUND`。物流状态枚举：`LABEL_CREATED`、`PICKED_UP`、`IN_TRANSIT`、`OUT_FOR_DELIVERY`、`DELIVERED`、`EXCEPTION`。事件按 `occurredAt DESC` 稳定排序。

## 9. 售后 API

### 9.1 资格检查

`POST /api/v1/after-sales/eligibility-checks`

该接口不改变订单或售后状态，但会执行确定性业务计算。

```json
{
  "orderNo": "ORD202607180001",
  "orderItemNo": "OI202607180001",
  "type": "RETURN_AND_REFUND",
  "quantity": 1,
  "reasonCode": "QUALITY_ISSUE"
}
```

响应：

```json
{
  "eligible": true,
  "type": "RETURN_AND_REFUND",
  "availableQuantity": 1,
  "policy": {
    "title": "数码商品售后政策",
    "version": "2026.1",
    "effectiveDate": "2026-01-01"
  },
  "constraints": ["商品需寄回并通过验收"],
  "calculationRef": "calc_01J..."
}
```

不符合资格时使用 `422 AFTER_SALES_NOT_ELIGIBLE`，`details.reasonCodes` 返回稳定原因码，不依赖自然语言解析。

### 9.2 创建操作预览

`POST /api/v1/after-sales/previews`

Header：`Idempotency-Key`

请求与资格检查相同，可额外携带 `calculationRef`。`calculationRef` 是短期计算引用，不是资格凭证；服务端创建预览时始终重读订单并重算。v1 一个售后申请只关联一个订单项，多订单项批量售后将来使用独立批量资源，不改变本端点语义。响应 `201`：

```json
{
  "operationId": "op_01J...",
  "operationType": "CREATE_AFTER_SALES",
  "businessRef": "OI202607180001",
  "resourceVersion": 0,
  "previewVersion": 1,
  "summary": {
    "afterSalesType": "RETURN_AND_REFUND",
    "quantity": 1,
    "goodsRefundAmount": "279.00",
    "shippingRefundAmount": "0.00",
    "totalRefundAmount": "279.00",
    "currency": "CNY"
  },
  "confirmationToken": "returned-once-token",
  "confirmationChallengeRequired": false,
  "expiresAt": "2026-07-18T03:35:00.000Z",
  "status": "WAITING_USER_CONFIRMATION"
}
```

确认令牌只在首次 `201` 响应返回，数据库只保存摘要。相同幂等键和请求重放时返回同一 operation，但 `confirmationToken` 为 `null`、`confirmationChallengeRequired=true`，不得保存或重放令牌原文；客户端随后使用下述重新签发端点。不同幂等键总是创建新 operation，并使同一主体、业务对象和操作类型的旧待确认 operation 进入 `EXPIRED`，避免多个有效确认并存。

### 9.3 重新签发确认挑战

`POST /api/v1/operations/{operationId}/confirmation-challenges`

Header：`Idempotency-Key`

```json
{
  "previewVersion": 1,
  "expectedVersion": 0
}
```

仅允许 operation 所有者在 `WAITING_USER_CONFIRMATION` 且预览未过期时调用。服务端使旧令牌摘要失效、生成新令牌摘要、递增 `resourceVersion`，并在 `200` 响应中返回一次新 `confirmationToken`。该接口应按用户和 operation 限流；旧令牌随后返回 `CONFIRMATION_INVALID`。

### 9.4 确认预览

`POST /api/v1/operations/{operationId}/confirm`

Header：`Idempotency-Key: <client-generated-key>`

```json
{
  "previewVersion": 1,
  "expectedVersion": 0,
  "confirmationToken": "returned-once-token"
}
```

可能响应：

- `200`：确认有效且无需审批，操作同步执行成功；
- `202`：确认有效，操作进入 `WAITING_APPROVAL` 或 `PROCESSING`；
- `409 PREVIEW_STALE`：关键状态变化，需重新预览和确认；
- `410 CONFIRMATION_EXPIRED`：确认已过期；
- `409 IDEMPOTENCY_CONFLICT`：同一幂等键对应不同请求摘要。

成功示例：

```json
{
  "operationId": "op_01J...",
  "status": "SUCCEEDED",
  "resourceVersion": 2,
  "result": {
    "afterSalesNo": "AS202607180001",
    "afterSalesStatus": "SUBMITTED",
    "refundAmount": "279.00"
  }
}
```

### 9.5 取消待确认操作

`POST /api/v1/operations/{operationId}/cancel`

Header：`Idempotency-Key`

```json
{
  "expectedVersion": 0,
  "reasonCode": "USER_CANCELLED"
}
```

只允许当前用户在 `allowedActions` 包含 `CANCEL` 时取消；通常覆盖 `WAITING_USER_CONFIRMATION` 和尚未被处理的 `WAITING_APPROVAL`。已进入 `PROCESSING` 或终态的操作不能通过该接口回滚。

### 9.6 查询操作

`GET /api/v1/operations/{operationId}`

这是所有确认、审批和业务执行状态的权威轮询入口：

```json
{
  "operationId": "op_01J...",
  "operationType": "CREATE_AFTER_SALES",
  "status": "WAITING_APPROVAL",
  "resourceVersion": 2,
  "previewVersion": 1,
  "summary": {
    "title": "退货退款",
    "totalAmount": "279.00",
    "currency": "CNY"
  },
  "approval": {
    "approvalNo": "AP202607180001",
    "status": "PENDING"
  },
  "result": null,
  "failure": null,
  "allowedActions": ["CANCEL"],
  "expiresAt": "2026-07-18T04:35:00.000Z",
  "updatedAt": "2026-07-18T03:22:00.000Z"
}
```

Operation 状态：`WAITING_USER_CONFIRMATION`、`CONFIRMED`、`WAITING_APPROVAL`、`PROCESSING`、`SUCCEEDED`、`FAILED`、`CANCELLED`、`EXPIRED`。终态为后四项。`result` 和 `failure` 字段始终存在：成功前 `result=null`，非失败状态 `failure=null`；成功结果使用受控的业务结果联合类型，失败只包含稳定错误码、可重试标志和安全说明。

### 9.7 售后列表

`GET /api/v1/after-sales/requests?status=UNDER_REVIEW&pageSize=20&cursor=...`

允许过滤：单个 `status`、`type`、`orderNo`、`createdFrom`、`createdTo`。时间范围最大 366 天，开始时间不得晚于结束时间。默认排序为 `createdAt DESC, afterSalesNo DESC`。

### 9.8 售后详情

`GET /api/v1/after-sales/requests/{afterSalesNo}`

响应至少包含：`afterSalesNo`、`type`、`status`、`orderNo`、订单项摘要、数量、金额快照、政策引用、`resourceVersion`、时间线、`allowedActions`、`createdAt` 和 `updatedAt`。时间线按发生时间升序，事件包含稳定 `eventType`/`reasonCode` 和用户可见说明，不暴露内部主键、审批规则细节或支付通道敏感信息。

## 10. 工单 API

### 10.1 创建工单预览

`POST /api/v1/tickets/previews`

Header：`Idempotency-Key`

```json
{
  "type": "LOGISTICS_EXCEPTION",
  "orderNo": "ORD202607180001",
  "subject": "物流长时间未更新",
  "description": "用户描述，最大 2000 字"
}
```

响应结构与售后预览一致，返回 `operationId`、`resourceVersion`、预览版本、确认令牌和潜在重复工单摘要。若确定性去重规则确认已有同类型未关闭工单，返回 `409 TICKET_ALREADY_EXISTS` 和可安全展示的现有 `ticketNo`，不创建第二个预览。

### 10.2 确认并创建工单

复用 `POST /api/v1/operations/{operationId}/confirm`。成功结果包含 `ticketNo` 和 `OPEN` 状态。

### 10.3 工单列表与详情

- `GET /api/v1/tickets?pageSize=20&cursor=...`
- `GET /api/v1/tickets/{ticketNo}`

列表允许单个 `status`、`type`、`orderNo` 过滤，默认 `createdAt DESC, ticketNo DESC`。详情返回 `ticketNo`、类型、主题、状态、优先级、关联订单摘要、`resourceVersion`、用户可见事件和 `allowedActions`。内部客服备注通过 `visibility=INTERNAL` 隔离，绝不进入用户响应。用户只能查看自己的工单；客服接口单独放在管理前缀并进行角色授权。

## 11. 审批 API

审批 API 仅允许 `APPROVER`/管理员角色，不能由普通用户或模型直接调用。

### 11.1 待审批列表

`GET /api/v1/admin/approvals?status=PENDING&pageSize=20&cursor=...`

### 11.2 审批详情

`GET /api/v1/admin/approvals/{approvalNo}`

返回 `approvalNo`、`status`、`resourceVersion`、脱敏且不可变的操作快照、快照校验摘要、风险级别、触发规则代码、申请时间、过期时间和 `allowedActions`。审批人不能修改快照；完整内部规则参数不返回前端。

### 11.3 审批决定

`POST /api/v1/admin/approvals/{approvalNo}/decisions`

Header：`Idempotency-Key`

```json
{
  "decision": "APPROVED",
  "reason": "材料完整，同意执行",
  "expectedVersion": 0
}
```

审批使用版本条件更新；重复相同决定返回首次结果，不同决定返回 `APPROVAL_STATUS_CONFLICT`。审批通过只触发恢复，不绕过执行前的最新状态校验。

若恢复异步进行，响应 `202`：

```json
{
  "approvalNo": "AP202607180001",
  "status": "APPROVED",
  "resourceVersion": 1,
  "operationId": "op_01J...",
  "operationStatus": "PROCESSING",
  "statusUrl": "/api/v1/operations/op_01J..."
}
```

## 12. 政策知识 API

### 12.1 用户政策检索

`POST /api/v1/policy-searches`

使用 POST 避免用户自然语言查询出现在 URL、浏览器历史和常规访问日志中。该端点是只读计算，不需要 `Idempotency-Key`。

```json
{
  "query": "耳机退货",
  "categoryCode": "DIGITAL",
  "policyType": "RETURN",
  "asOfDate": "2026-07-19",
  "maxCitations": 5
}
```

`asOfDate` 缺省为服务端当前业务日期；普通用户只能查询当前日期，历史日期仅管理端评测工具允许。`maxCitations` 默认 3、最大 5。

响应：

```json
{
  "answerable": true,
  "answer": "符合当前政策条件的质量问题商品可以申请退货退款，最终资格以具体订单校验为准。",
  "citations": [
    {
      "documentTitle": "数码商品售后政策",
      "documentVersion": "2026.1",
      "effectiveDate": "2026-01-01",
      "section": "质量问题退货",
      "summary": "符合条件的质量问题商品可申请退货退款。"
    }
  ]
}
```

无可靠证据时仍返回 `200`，但 `answerable=false`、`answer=null`、`citations=[]`，并提供稳定 `reasonCode=KNOWLEDGE_NOT_FOUND`；向量库不可用返回 `503 VECTOR_STORE_UNAVAILABLE`。政策检索结果不是售后资格或执行授权。

### 12.2 管理端文档接口

- `POST /api/v1/admin/knowledge/documents`：以 JSON `contentMarkdown` 创建草稿，Header 必须包含幂等键；
- `GET /api/v1/admin/knowledge/documents/{documentNo}`：查询版本、校验和、状态和 `resourceVersion`；
- `POST /api/v1/admin/knowledge/documents/{documentNo}/publish`：提交 `expectedVersion`，校验并异步发布；
- `POST /api/v1/admin/knowledge/documents/{documentNo}/deactivate`：提交 `expectedVersion`，停止用于新检索；
- `GET /api/v1/admin/knowledge/documents`：版本列表；
- `GET /api/v1/admin/knowledge/jobs/{jobId}`：查询切分、Embedding、向量写入和发布任务。

创建草稿返回 `201`；发布返回 `202`、`jobId`、`statusUrl` 和 `resourceVersion`。Job 状态固定为 `QUEUED`、`RUNNING`、`SUCCEEDED`、`FAILED`、`CANCELLED`。只有 Job 成功且 MySQL 元数据与 Qdrant 校验一致后，文档才能原子切换为 `PUBLISHED`。文档不能包含真实用户数据，发布前必须生成校验和并完成 Prompt Injection 安全检查。

## 13. Agent API

### 13.1 创建会话

`POST /api/v1/agent/sessions`

Header：`Idempotency-Key`

```json
{
  "channel": "WEB"
}
```

响应 `201` 包含 `sessionId`、`status=ACTIVE`、`resourceVersion=0`、`createdAt`，归属来自当前认证用户。同一幂等键重放返回同一 session。

### 13.2 发送消息

`POST /api/v1/agent/sessions/{sessionId}/messages`

Header：`Idempotency-Key`

```json
{
  "content": "这个耳机有杂音，帮我退款"
}
```

Agent 执行耗时不可预测，因此该端点固定返回 `202`，不根据运行快慢切换同步/异步响应：

```json
{
  "userMessageId": "msg_01J...",
  "runId": "run_01J...",
  "status": "RUNNING",
  "resourceVersion": 0,
  "statusUrl": "/api/v1/agent/runs/run_01J..."
}
```

响应设置 `Location` 和 `Retry-After`。消息持久化与 Run 创建必须处于同一事务；相同幂等键不能创建第二条用户消息或第二个 Run。写操作确认仍复用统一 operation 接口，避免把自然语言“确认”直接当作执行授权；若未来支持自然语言确认，后端仍必须绑定具体 operation、版本和一次性确认挑战。

### 13.3 查询会话和运行

- `GET /api/v1/agent/sessions/{sessionId}/messages?pageSize=50&cursor=...`
- `GET /api/v1/agent/runs/{runId}`
- `POST /api/v1/agent/runs/{runId}/cancel`

Run 查询响应固定包含 `runId`、`sessionId`、`status`、`resourceVersion`、用户可见 `steps[]`、`assistantMessage`、`pendingOperation`、`failure`、`startedAt` 和 `completedAt`。未产生的对象返回 `null`，数组返回 `[]`。等待确认时 `pendingOperation` 至少包含 operationId、预览摘要、版本、过期时间和查询 URL。

取消 Run 必须提交 `Idempotency-Key` 和 `{ "expectedVersion": 2 }`。只有 `allowedActions` 包含 `CANCEL` 时可取消；取消 Run 不自动撤销已经成功的业务操作。普通用户的 Run 详情不暴露完整 Prompt、内部思维过程、工具秘密参数或其他用户数据，只返回用户可理解的步骤摘要。

## 14. 外部回调与运维 API

### 14.1 外部回调边界

支付退款和物流提供方回调不属于用户 API，不使用用户 JWT，也不开放给 Agent：

- `POST /api/internal/v1/callbacks/refunds/{providerCode}`
- `POST /api/internal/v1/callbacks/logistics/{providerCode}`

提供方适配器必须先基于原始请求体校验签名、时间戳和重放窗口，再解析 JSON。使用提供方事件号及业务请求号双重幂等；未知业务号返回提供方协议要求的安全响应并告警，不自动创建本地业务记录。回调处理只推进允许的状态转换，不能覆盖终态。

不同提供方的成功确认格式可能不同，由适配器映射，不能强迫外部系统使用 ShopPilot envelope。每接入一个提供方前必须新增独立协议文档、签名测试向量、重复回调测试和超时补偿测试。

### 14.2 健康端点

- `GET /actuator/health`：公开，只返回总体状态，不暴露连接串和依赖细节；
- `GET /actuator/info`：可公开有限构建信息；
- 其他 Actuator 端点默认不对公网开放。

## 15. 错误码目录

| 分类 | 错误码 |
| --- | --- |
| 认证权限 | `AUTHENTICATION_REQUIRED`, `INVALID_CREDENTIALS`, `TOKEN_EXPIRED`, `ACCESS_DENIED` |
| 协议参数 | `VALIDATION_FAILED`, `CURSOR_INVALID`, `NOT_ACCEPTABLE`, `UNSUPPORTED_MEDIA_TYPE`, `PAYLOAD_TOO_LARGE`, `IDEMPOTENCY_KEY_REQUIRED`, `RATE_LIMITED` |
| 通用资源 | `RESOURCE_NOT_FOUND`, `OPERATION_NOT_FOUND`, `OPERATION_STATUS_CONFLICT`, `VERSION_CONFLICT` |
| 会话运行 | `AGENT_SESSION_NOT_FOUND`, `AGENT_RUN_NOT_FOUND`, `AGENT_RUN_STATUS_CONFLICT`, `AGENT_STEP_LIMIT_EXCEEDED` |
| 订单商品 | `PRODUCT_NOT_FOUND`, `ORDER_NOT_FOUND`, `ORDER_ITEM_NOT_FOUND` |
| 订单物流 | `ORDER_STATUS_CONFLICT`, `LOGISTICS_NOT_FOUND`, `LOGISTICS_PROVIDER_UNAVAILABLE` |
| 售后工单 | `AFTER_SALES_NOT_ELIGIBLE`, `AFTER_SALES_ALREADY_EXISTS`, `REFUND_CALCULATION_FAILED`, `PREVIEW_STALE`, `TICKET_ALREADY_EXISTS`, `TICKET_NOT_FOUND` |
| 确认审批 | `USER_CONFIRMATION_REQUIRED`, `CONFIRMATION_EXPIRED`, `CONFIRMATION_INVALID`, `APPROVAL_REQUIRED`, `APPROVAL_PENDING`, `APPROVAL_REJECTED`, `APPROVAL_STATUS_CONFLICT` |
| 幂等并发 | `IDEMPOTENCY_CONFLICT`, `OPERATION_PROCESSING` |
| Agent/知识 | `MODEL_OUTPUT_INVALID`, `TOOL_EXECUTION_FAILED`, `KNOWLEDGE_NOT_FOUND`, `VECTOR_STORE_UNAVAILABLE` |
| 外部系统 | `EXTERNAL_SERVICE_TIMEOUT`, `EXTERNAL_SERVICE_UNAVAILABLE`, `CALLBACK_SIGNATURE_INVALID` |
| 系统 | `INTERNAL_ERROR` |

Controller 骨架阶段允许返回 `501 FEATURE_NOT_IMPLEMENTED`，明确表示路由契约已经建立但业务 Facade 尚未完成。该错误不得在对应 Phase 宣布完成或生产发布后继续存在。

错误码一旦被客户端或工作流使用，不应随意重命名。流程分支只读取错误码和结构化字段，不解析 `message`。

核心错误码与 HTTP 映射：

| HTTP | 错误码示例 | 是否可直接重试 |
| --- | --- | :---: |
| `400` | `VALIDATION_FAILED`, `CURSOR_INVALID`, `CONFIRMATION_INVALID` | 否 |
| `401` | `AUTHENTICATION_REQUIRED`, `INVALID_CREDENTIALS`, `TOKEN_EXPIRED` | 重新认证 |
| `403` | `ACCESS_DENIED` | 否 |
| `404` | 各类 `*_NOT_FOUND` | 否 |
| `409` | `VERSION_CONFLICT`, `PREVIEW_STALE`, `IDEMPOTENCY_CONFLICT`, `*_STATUS_CONFLICT` | 先重新读取 |
| `410` | `CONFIRMATION_EXPIRED` | 重新创建预览 |
| `413` | `PAYLOAD_TOO_LARGE` | 缩小请求 |
| `415` | `UNSUPPORTED_MEDIA_TYPE` | 修正 `Content-Type` |
| `422` | `AFTER_SALES_NOT_ELIGIBLE` | 条件改变后再试 |
| `429` | `RATE_LIMITED` | 按 `Retry-After` |
| `503` | `VECTOR_STORE_UNAVAILABLE`, `EXTERNAL_SERVICE_UNAVAILABLE` | 按结构化标志 |
| `504` | `EXTERNAL_SERVICE_TIMEOUT` | 先查询业务结果 |

`406 NOT_ACCEPTABLE` 在 `Accept` 不支持时使用。`500 INTERNAL_ERROR` 不标记为客户端可直接重试；对于可能已经改变状态的写请求，客户端必须先按 operation、业务号或幂等键查询结果。

## 16. 幂等契约

适用接口：Token 刷新/登出、预览创建、确认挑战签发、操作确认/取消、审批决定、知识写命令、Agent 会话/消息/取消、回调处理，以及任何创建售后/工单/退款的内部命令。

幂等作用域由认证主体（或已验证的回调提供方）、HTTP 方法、规范化路径和业务动作组成。请求摘要包含路径参数、影响语义的 query 和规范化 JSON body，不包含 Trace Header、传输时间或无语义 Header。JSON 规范化必须固定字段排序和数字/字符串表示，不能直接散列原始字节。

服务端保存：调用主体、作用域、`Idempotency-Key`、请求摘要、`PROCESSING/SUCCEEDED/FAILED` 状态、首次 HTTP 状态、业务结果引用、失败分类和过期策略。敏感响应只保存安全结果引用，不保存确认令牌、JWT 或 refresh token 原文。

| 已有记录 | 服务行为 |
| --- | --- |
| 相同键 + 相同摘要 + `SUCCEEDED` | 返回首次成功结果，不重复执行 |
| 相同键 + 相同摘要 + `PROCESSING` | 返回 `202 OPERATION_PROCESSING` |
| 相同键 + 相同摘要 + 可重试失败 | 按错误类型和重试策略处理 |
| 相同键 + 不同摘要 | 返回 `409 IDEMPOTENCY_CONFLICT` |

处理顺序固定为：验证认证和 key 格式 → 基础 Schema 校验 → 原子取得幂等执行权 → 执行业务事务 → 保存结果引用。并发请求中只有一个取得执行权，其他请求返回首次结果或 `202 OPERATION_PROCESSING`。

普通业务命令的幂等记录至少保留 7 天，且不能早于关联 operation 的恢复窗口；退款和外部回调记录按财务/审计保留期保存。过期后相同 key 可能被视为新请求，因此客户端不得跨业务动作长期复用 key。

确认令牌等只返回一次的秘密不进入幂等响应缓存。网络丢失时客户端根据重放得到的 operationId 调用确认挑战重新签发端点。

## 17. API 契约测试与交付门禁

每个端点进入实现前必须完成以下最小垂直切片：

1. 在 OpenAPI 中定义路径、认证、请求、响应和示例；
2. 生成/校验后端 DTO 与前端类型，禁止同义字段使用不同名称；
3. 增加 Controller 契约测试，覆盖成功和每个已声明 HTTP 状态；
4. 增加业务 Facade 测试，覆盖身份、归属、状态、版本和幂等；
5. 如有数据库变化，新增不可变迁移和 MySQL 集成测试；
6. 对 OpenAPI 执行破坏性变更检测；
7. 更新本文的实现状态，不把未实现端点发布为可用。

实现顺序采用纵向切片，建议依次为：认证与当前用户 → 订单/物流只读 → 售后资格 → 预览/Operation → 售后执行 → 工单 → Agent → 知识 → 审批。不要先批量创建所有 Controller 和空 DTO，再集中补业务规则。

### 17.1 API 安全测试清单

- 未认证访问和过期 JWT；
- 普通用户查询他人订单、物流、售后、工单、Agent session；
- 请求体伪造 `userId`、角色或审批结果；
- 分页大小和游标篡改；
- 未确认、确认过期、预览版本变化；
- 幂等键重放和相同键不同请求；
- 审批越权、重复决定和版本冲突；
- 回调签名错误和重复回调；
- 超长文本、恶意 JSON、Prompt Injection 和敏感数据回显；
- 错误响应不泄露堆栈、SQL、连接串或资源是否属于其他用户。
