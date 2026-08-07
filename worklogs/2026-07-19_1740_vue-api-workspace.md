# 工作记录：实现 Vue 业务前端并对接 Controller API

| 字段 | 内容 |
| --- | --- |
| 日期 | 2026-07-19 17:40（Asia/Shanghai） |
| 状态 | COMPLETED |
| 类型 | 前端 / API 对接 / 测试 / 浏览器验收 |

## 目标

- 按照 `docs/api.md` 实现 Vue 3 业务前端。
- 集中封装 Controller API、鉴权、统一响应、幂等键和错误处理。
- 覆盖订单、物流、售后确认、工单、政策查询、Agent 和管理端主要业务界面。
- 后端能力仍为 501 占位时明确展示真实状态，不使用模拟业务数据或模拟令牌。

## 范围

- 前端 API 客户端、类型、会话状态和路由。
- 应用外壳、登录页、工作台、订单/物流、售后、工单、政策、Agent 和管理页面。
- API 路径及幂等 Header 单元测试。
- 桌面与移动端浏览器验收。
- 不修改后端 Controller 或实现后端业务 Facade。
- 不在用户前端封装提供商内部回调接口；退款和物流回调只应由外部服务商调用。

## 完成内容

- 新增统一 Axios 响应解包、Bearer Token 注入、稳定 `ApiError` 和客户端幂等键生成。
- 按模块封装认证、当前用户、元数据、商品、订单、物流、售后、Operation、工单、审批、政策、知识管理和 Agent API。
- 新增 TypeScript DTO，覆盖分页、订单详情、物流轨迹、资格检查、Operation、政策引用和 Agent Run 等核心契约。
- 实现左侧业务导航、顶部后端连接状态、用户状态及桌面/移动端响应式外壳。
- 实现登录、工作台、订单列表与详情、物流时间线、售后资格/预览/确认、工单预览、政策检索、Agent 会话和管理列表页面。
- 写操作统一携带 `Idempotency-Key`；确认操作提交预览版本、资源版本和一次性确认令牌。
- 对 401、501、网络错误和通用 API 错误提供明确、非伪成功的界面反馈。
- Element Plus 改为按已使用组件注册，生产主 JS 从约 1070 kB 降至约 478 kB，消除大 Chunk 警告。
- 更新 README 当前进度。

## 主要文件

- `frontend/src/api/http.ts`
- `frontend/src/api/services.ts`
- `frontend/src/api/types.ts`
- `frontend/src/state/session.ts`
- `frontend/src/components/AppShell.vue`
- `frontend/src/components/ApiFeedback.vue`
- `frontend/src/components/UiIcon.vue`
- `frontend/src/views/*.vue`
- `frontend/src/assets/main.css`
- `frontend/src/router/index.ts`
- `frontend/tests/services.test.ts`
- `README.md`

## 验证结果

| 验证项 | 结果 | 说明 |
| --- | --- | --- |
| TypeScript | 通过 | `vue-tsc -b` 无错误 |
| 前端测试 | 通过 | Vitest：2 个测试文件、4 个测试全部通过 |
| 生产构建 | 通过 | Vite 转换 1684 个模块并成功生成 `dist/` |
| Bundle | 通过 | 主 JS 478.38 kB / gzip 170.98 kB，无大 Chunk 警告 |
| API 契约测试 | 通过 | 验证登录、订单过滤路径及售后预览幂等 Header |
| 桌面浏览器 | 通过 | 1440×1000 工作台渲染正常，无横向溢出、无控制台错误 |
| 移动浏览器 | 通过 | 390×844 无横向溢出，抽屉导航可正常展开 |
| 核心交互 | 通过 | 政策查询可输入并提交，后端未运行时正确展示网络错误 |
| 页面检查 | 通过 | 工作台、售后、政策页面完成 DOM 与视觉检查 |
| Git 差异检查 | 未执行 | 当前工作目录没有可用的 Git 元数据 |

## 视觉验收记录

- 布局：桌面采用固定业务导航、顶部上下文和内容工作区；移动端导航收起为抽屉。
- 字体：标题、正文、控制、表格及说明文字均设置明确字号和字重，未依赖浏览器默认控制字体。
- 色彩：使用真实白色表面、冷灰背景、深墨文字、翡翠绿主色、琥珀等待状态和克制错误色。
- 容器：订单与管理内容保持列表/表格模型，没有改造成重复卡片网格。
- 图标：使用统一 1.8px 线性 SVG 图标，按钮和导航保持一致的视觉重量。
- 交互：政策查询、移动导航、错误反馈以及路由切换均已验证。
- Above-the-fold 文案：只使用项目业务语义，没有增加营销指标、装饰标签或虚假能力声明。

## 关键决策

- 用户前端不封装 `/api/internal/v1/callbacks/**`，避免把服务商验签入口暴露成普通客户端功能。
- Access Token 和 Refresh Token 当前按既有前端阶段保存在 localStorage；真实认证落地时应结合安全模型评估 HttpOnly Cookie 或更严格的令牌存储策略。
- 后端 Controller 当前统一返回 501，因此页面保留完整交互结构但不注入模拟订单、政策、确认令牌或 Agent 结果。
- 使用 frontend-app-builder 与 imagegen skill；内置概念图生成连续两次因网络错误失败，按 skill 规则未擅自切换到需要 API Key 的 CLI 备用路径。

## 环境处理

- 本机工作区依赖最初只包含 Linux ARM 的 Rollup/esbuild 可选二进制。
- 按 `package-lock.json` 中既有精确版本补齐 `@rollup/rollup-darwin-arm64@4.62.2` 和 `@esbuild/darwin-arm64@0.28.1` 到本地 `node_modules`，未修改依赖版本或锁文件。
- 临时浏览器验收截图已移出工作区，开发服务器已停止。

## 未完成或风险

- 后端业务 Facade、JWT 和数据库能力尚未实现，实际调用仍会返回 501、401 或网络错误；前端对接完成不代表端到端业务可用。
- 由于概念图服务网络失败，无法执行 skill 要求的“生成概念图与最终截图逐像素对照”；已完成代码化设计规范、桌面/移动 DOM 指标和最终浏览器截图检查。
- 当前仍引入 Element Plus 完整 CSS，后续若对首屏体积有严格预算，可再引入官方按需样式工具并增加样式回归测试。
- 管理端目前提供审批和知识列表骨架；决定审批、创建/发布/停用知识文档的 API 已封装，待后端权限与业务实现后再开放完整表单。
