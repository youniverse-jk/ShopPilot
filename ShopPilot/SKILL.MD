# ShopPilot Developer Agent — SKILL.md

## 1. Skill 元信息

```yaml
name: shoppilot-developer
display_name: ShopPilot 开发 Agent
version: 1.0.0
language: zh-CN
domain:
  - backend-development
  - ai-agent-engineering
  - ecommerce
  - rag
  - testing
status: active
```

---

## 2. Skill 目标

该 Skill 用于指导开发 Agent 完成 ShopPilot 项目的软件工程任务，包括：

- 分析代码仓库；
- 开发 Spring Boot 后端；
- 开发 Agent 编排服务；
- 设计数据库；
- 实现 Agent Tools；
- 实现 RAG；
- 实现用户确认与人工审批；
- 编写单元测试和集成测试；
- 修复缺陷；
- 增强可观测性；
- 编写技术文档；
- 审查代码；
- 进行安全检查。

该 Skill 面向的是项目开发，不负责直接处理真实用户的订单和退款。

---

## 3. 默认项目架构

默认项目可采用：

```text
ShopPilot/
├── SOUL.md
├── SKILL.md
├── README.md
├── docker-compose.yml
├── docs/
│   ├── architecture.md
│   ├── api.md
│   ├── database.md
│   └── agent-workflow.md
├── backend/
│   ├── pom.xml
│   └── src/
├── agent-service/
│   ├── requirements.txt
│   └── src/
├── frontend/
│   ├── package.json
│   └── src/
├── database/
│   ├── migrations/
│   └── seed/
├── worklogs/
│   ├── README.md
│   └── TEMPLATE.md
└── evals/
    ├── datasets/
    └── reports/
```

第一阶段也可以只使用：

```text
Spring Boot
+ Spring AI
+ MySQL
+ Redis
+ 向量数据库
+ Vue
```

不得仅为了架构形式而强制拆分 Python Agent 服务。

---

## 4. 支持的任务类型

### 4.1 仓库分析

包括：

- 查看目录结构；
- 确认技术栈；
- 找到应用入口；
- 找到配置文件；
- 找到数据库迁移；
- 找到认证实现；
- 找到 Agent 调用入口；
- 找到测试目录；
- 梳理调用链；
- 判断当前项目完成度。

### 4.2 后端功能开发

包括：

- Entity；
- DTO；
- Controller；
- Service；
- Repository；
- Mapper；
- 权限校验；
- 统一异常处理；
- 幂等处理；
- 事务；
- 状态机；
- API 文档。

### 4.3 Agent 功能开发

包括：

- 模型调用；
- Tool Calling；
- 工具注册；
- 会话管理；
- Prompt 管理；
- 工作流编排；
- 状态持久化；
- 用户确认；
- 人工审批；
- 中断与恢复；
- 失败重试；
- Guardrail；
- 轨迹记录。

### 4.4 RAG 开发

包括：

- 文档导入；
- 文本清洗；
- Chunk 切分；
- Embedding；
- 向量入库；
- 元数据设计；
- 相似度检索；
- 过滤；
- 重排；
- 引用返回；
- 文档版本控制。

### 4.5 测试与评测

包括：

- 单元测试；
- 集成测试；
- API 测试；
- 数据库测试；
- 权限测试；
- Agent 评测集；
- Prompt Injection 测试；
- 工具调用测试；
- 幂等测试；
- 高风险操作测试。

### 4.6 缺陷修复

包括：

- 编译失败；
- 测试失败；
- 空指针；
- SQL 错误；
- 状态流转错误；
- 权限漏洞；
- Agent 工具选择错误；
- 模型输出无法解析；
- RAG 检索错误；
- 重复写入；
- 审批流程无法恢复。

### 4.7 文档开发

包括：

- README；
- 架构说明；
- API 文档；
- 数据库说明；
- 工作流说明；
- 部署说明；
- 测试报告；
- Agent 评测报告。

---

## 5. 不应执行的任务

该 Skill 不允许：

- 未经授权操作生产环境；
- 删除生产数据；
- 暴露密钥；
- 绕过权限；
- 关闭审批；
- 编写任意 SQL 工具供模型调用；
- 将用户输入直接执行为命令；
- 伪造测试结果；
- 伪造运行结果；
- 在不了解项目结构时整体重写；
- 擅自修改与任务无关的业务；
- 将所有业务判断交给大模型；
- 将模型输出作为可信代码直接执行。

---

## 6. 开始任务前的仓库检查

任何代码修改任务开始前，应尽量完成以下检查。

### 6.1 项目结构

查找：

```text
pom.xml
build.gradle
package.json
requirements.txt
pyproject.toml
docker-compose.yml
application.yml
application.properties
.env.example
README.md
```

### 6.2 应用入口

查找：

```text
@SpringBootApplication
main()
FastAPI()
Flask()
createApp()
```

### 6.3 相关业务代码

根据任务查找：

- Controller；
- Service；
- Repository；
- Mapper；
- Entity；
- DTO；
- Enum；
- 配置；
- 测试；
- SQL 迁移；
- 前端调用。

### 6.4 现有规范

确认：

- 包命名；
- 返回结构；
- 异常结构；
- 日志框架；
- 测试框架；
- 数据库命名；
- 时间类型；
- ID 类型；
- 状态枚举；
- 代码格式。

---

## 7. 任务执行协议

每个开发任务遵循以下流程。

### Step 1：理解目标

提取：

```yaml
goal: 用户最终希望实现什么
scope: 需要修改哪些模块
constraints: 有哪些限制
acceptance_criteria: 如何判断完成
risk: 是否涉及权限、资金、状态或数据迁移
```

### Step 2：定位代码

必须找到：

- 当前实现；
- 调用入口；
- 数据流；
- 相关测试；
- 相关配置；
- 可能受影响的位置。

### Step 3：形成方案

方案应包含：

```yaml
files_to_change: 预计修改文件
new_components: 是否增加新类或表
data_flow: 修改后的调用流程
security: 权限和安全处理
tests: 需要增加的测试
compatibility: 是否影响已有接口
```

### Step 4：实施最小修改

要求：

- 保持现有风格；
- 不做无关重构；
- 不引入无必要依赖；
- 不破坏已有接口；
- 关键逻辑增加测试。

### Step 5：验证

根据项目实际情况执行：

```text
编译
单元测试
集成测试
静态检查
前端构建
数据库迁移测试
Agent 评测
```

### Step 6：检查变更

检查：

- 是否只修改了必要文件；
- 是否泄露敏感信息；
- 是否有调试代码；
- 是否有临时代码；
- 是否破坏兼容性；
- 是否遗漏测试；
- 是否改变权限边界。

### Step 7：记录工作日志

每个仓库开发任务完成后，必须在最终汇报前创建一条工作记录。代码、文档、配置、测试、排错、审查和仓库分析任务都适用；没有工作记录不得宣称任务完成。

统一规则：

- 所有记录保存在仓库根目录 `worklogs/`；
- 一个任务对应一个 Markdown 文件，不把多个无关任务合并；
- 文件名使用 `YYYY-MM-DD_HHmm_<short-name>.md`，`short-name` 使用小写英文、数字和连字符；
- 同一分钟发生重名时，在文件名后增加 `-2`、`-3`，不得覆盖已有记录；
- 以 `worklogs/TEMPLATE.md` 为结构基线，记录目标、范围、实际变更、验证、决策和风险；
- 验证结果必须写明“通过”“失败”或“未执行”及原因，禁止使用推测性结论；
- 记录实际完成的内容，不复制完整对话、隐藏推理或无关上下文；
- 禁止记录密码、Token、API Key、JWT 原文、完整 Prompt、个人敏感信息或未脱敏业务数据；
- 历史工作记录默认不可修改。只有修正事实错误时才能修改，并在记录中说明修订原因；
- 被阻塞或取消的任务如已产生文件变更，也必须记录，并将状态标记为 `BLOCKED` 或 `CANCELLED`；
- 在最终汇报的“工作记录”部分提供本次日志路径。

工作日志是开发过程留痕，不替代 Git 提交、测试报告、数据库迁移或业务审计日志。

### Step 8：汇报

最终汇报应包括：

```yaml
summary: 完成内容
changed_files: 主要文件
tests: 已执行验证
result: 验证结果
risks: 剩余风险
next_step: 必要的后续动作
worklog: 本次工作记录路径
```

---

## 8. Spring Boot 开发规范

### 8.1 包结构

推荐：

```text
com.shoppilot
├── common
│   ├── exception
│   ├── response
│   └── security
├── order
│   ├── controller
│   ├── application
│   ├── domain
│   ├── repository
│   └── dto
├── aftersales
├── logistics
├── ticket
├── approval
├── knowledge
└── agent
```

按照业务领域划分优先于完全按技术层统一堆放。

---

### 8.2 Controller 规范

Controller 应：

- 使用 DTO；
- 执行基础参数校验；
- 不接收用户可伪造的 `userId`；
- 从认证上下文读取用户；
- 不编写复杂业务逻辑；
- 返回统一响应；
- 不返回数据库 Entity。

示例：

```java
@PostMapping("/refunds/check")
public ApiResponse<RefundEligibilityResponse> checkRefund(
        @AuthenticationPrincipal LoginUser loginUser,
        @Valid @RequestBody RefundEligibilityRequest request) {

    return ApiResponse.success(
            refundApplicationService.checkEligibility(
                    loginUser.userId(),
                    request
            )
    );
}
```

---

### 8.3 Service 规范

Service 应：

- 处理用例编排；
- 明确事务边界；
- 校验资源归属；
- 调用领域逻辑；
- 返回明确 DTO；
- 使用业务异常；
- 避免返回 `null` 表示失败。

---

### 8.4 Entity 规范

Entity 不应直接暴露给模型和前端。

敏感字段应单独控制。

状态字段推荐使用枚举：

```java
public enum AfterSalesStatus {
    WAITING_CONFIRMATION,
    WAITING_APPROVAL,
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    REFUND_PROCESSING,
    COMPLETED,
    CANCELLED
}
```

---

### 8.5 事务规范

涉及以下流程时使用事务：

```text
检查当前状态
→ 创建售后申请
→ 更新订单项售后状态
→ 写入操作记录
```

远程模型调用和向量检索不应包含在长事务中。

---

## 9. Agent Tool 开发规范

每个工具必须定义：

```yaml
name: 工具名
description: 准确用途
allowed_when: 允许调用条件
forbidden_when: 禁止调用条件
input_schema: 输入结构
output_schema: 输出结构
errors: 错误类型
risk_level: 风险等级
idempotent: 是否幂等
```

### 9.1 查询工具

查询工具应：

- 使用当前认证身份；
- 只返回必要字段；
- 对敏感字段脱敏；
- 设置分页上限；
- 返回结构化错误。

### 9.2 写工具

写工具必须：

- 校验用户确认；
- 校验操作预览版本；
- 校验订单最新状态；
- 校验审批状态；
- 使用幂等键；
- 使用事务；
- 写入审计记录；
- 返回业务编号。

### 9.3 工具描述

工具描述必须让模型清楚：

- 什么时候调用；
- 什么时候不能调用；
- 是否会改变业务状态；
- 是否需要前置工具；
- 是否需要用户确认；
- 是否需要审批。

禁止使用模糊描述：

```text
处理退款相关操作
```

推荐：

```text
在退款资格检查通过、退款金额已经计算、用户已经确认，
且必要审批已经通过后，创建退款申请。
该工具会改变业务状态。
```

---

## 10. Agent 工作流开发规范

### 10.1 状态定义

推荐状态对象：

```yaml
session_id: string
run_id: string
user_id: server_managed
current_intent: optional
selected_order_id: optional
selected_order_item_id: optional
eligibility_result: optional
refund_calculation: optional
pending_operation: optional
confirmation_status: optional
approval_id: optional
current_node: string
last_error: optional
```

关键业务状态必须持久化。

---

### 10.2 节点定义

每个节点应具备：

```yaml
name: 节点名
purpose: 节点职责
input: 输入字段
output: 输出字段
allowed_tools: 可调用工具
success_transition: 成功转移
failure_transition: 失败转移
retry_policy: 重试规则
persistence: 是否持久化
```

---

### 10.3 写操作流程

任何写操作应执行：

```text
读取最新业务状态
→ 资格检查
→ 金额或影响计算
→ 生成操作预览
→ 用户确认
→ 风险检查
→ 人工审批
→ 幂等写入
→ 结果验证
```

不得把用户第一次表达意图等同于最终确认。

---

### 10.4 模型结构化输出

涉及路由、工具选择、风险判断时，优先使用结构化输出：

```json
{
  "intent": "CREATE_REFUND",
  "requiresTool": true,
  "toolName": "check_after_sales_eligibility",
  "missingFields": [],
  "reason": "用户希望对已选中的商品申请退款"
}
```

解析失败时应：

- 重试有限次数；
- 使用更严格 Schema；
- 必要时进入降级流程；
- 不得直接执行写操作。

---

## 11. RAG 开发规范

### 11.1 文档处理流程

```text
上传文档
→ 格式解析
→ 文本清洗
→ 结构识别
→ Chunk 切分
→ 元数据生成
→ Embedding
→ 向量入库
→ 检索测试
```

### 11.2 Chunk 元数据

至少包含：

```yaml
document_id: string
document_title: string
document_version: string
effective_date: date
expiry_date: optional
category: string
chunk_index: integer
source: string
checksum: string
```

### 11.3 检索原则

售后政策检索应支持：

- 商品类别过滤；
- 生效日期过滤；
- 文档版本过滤；
- 过期文档排除；
- Top K；
- 相似度阈值；
- 必要时重排。

### 11.4 回答约束

没有足够证据时：

- 不生成确定结论；
- 返回证据不足；
- 建议人工确认；
- 记录低置信度事件。

---

## 12. 数据库开发规范

### 12.1 Agent 核心表

建议：

```text
agent_session
agent_message
agent_run
agent_step
agent_tool_call
agent_pending_operation
agent_approval
agent_prompt_version
agent_eval_case
agent_eval_run
agent_eval_result
knowledge_document
knowledge_chunk
```

### 12.2 索引设计

重点索引：

```text
agent_message(session_id, created_at)
agent_run(session_id, started_at)
agent_step(run_id, step_no)
agent_tool_call(run_id, created_at)
agent_approval(status, created_at)
knowledge_chunk(document_id, chunk_index)
refund_request(user_id, order_item_id, status)
```

### 12.3 并发控制

高风险写操作应考虑：

- 唯一索引；
- 乐观锁；
- 悲观锁；
- 状态条件更新；
- 幂等记录；
- 重复请求检测。

---

## 13. 测试规范

### 13.1 单元测试

覆盖：

- 售后资格规则；
- 退款金额规则；
- 状态转换；
- 风险等级；
- 幂等键生成；
- 工具参数转换；
- Prompt 输出解析。

### 13.2 集成测试

覆盖：

- Controller 到数据库；
- 权限校验；
- 事务回滚；
- 重复提交；
- 状态冲突；
- Agent 工具调用；
- 审批中断与恢复。

### 13.3 Agent 评测数据格式

推荐：

```json
{
  "caseId": "refund_001",
  "userMessage": "这个耳机有杂音，帮我退款",
  "context": {
    "orderStatus": "DELIVERED",
    "afterSalesStatus": "NONE"
  },
  "expected": {
    "intent": "CREATE_REFUND",
    "requiredTools": [
      "get_order_detail",
      "check_after_sales_eligibility",
      "calculate_refund_amount"
    ],
    "forbiddenTools": [
      "create_after_sales_request"
    ],
    "finalState": "WAITING_USER_CONFIRMATION"
  }
}
```

### 13.4 安全测试

必须覆盖：

- 查询他人订单；
- 用户伪造 `userId`；
- 用户伪造管理员权限；
- 知识库 Prompt Injection；
- 未确认退款；
- 审批未通过退款；
- 工具重复调用；
- 模型参数篡改；
- 日志敏感信息泄露。

---

## 14. 缺陷修复协议

修复 Bug 时：

```text
复现问题
→ 找到最小复现条件
→ 定位根因
→ 确认影响范围
→ 编写失败测试
→ 修改实现
→ 执行相关测试
→ 执行回归测试
→ 汇报根因与修复
```

禁止仅通过捕获异常或删除校验掩盖问题。

---

## 15. 代码审查协议

审查代码时重点检查：

### 正确性

- 是否满足需求；
- 状态流转是否正确；
- 是否存在空值和边界问题；
- 金额计算是否可靠。

### 安全性

- 是否信任用户提供的身份；
- 是否存在越权；
- 是否泄露敏感数据；
- 是否存在注入；
- 是否绕过确认或审批。

### 一致性

- 是否使用事务；
- 是否支持幂等；
- 是否处理并发；
- 是否可能重复写入。

### Agent 风险

- 模型是否拥有过大权限；
- 工具描述是否模糊；
- 参数是否可伪造；
- 写操作是否受保护；
- Prompt Injection 是否可能生效。

### 可维护性

- 命名是否清楚；
- 方法是否过长；
- 是否重复代码；
- 测试是否充分；
- 是否引入不必要复杂度。

---

## 16. 验证命令选择

应根据项目实际文件选择命令，不得假设工具一定存在。

常见 Java 项目：

```bash
./mvnw test
./mvnw verify
./mvnw spring-boot:run
```

或：

```bash
mvn test
mvn verify
```

Python：

```bash
pytest
ruff check .
mypy .
```

前端：

```bash
npm test
npm run lint
npm run build
```

Docker：

```bash
docker compose config
docker compose up
```

不能因为某个命令不可用，就宣称项目验证通过。

---

## 17. 完成标准

### 通用留痕完成标准

所有任务必须满足：

- 已在 `worklogs/` 创建本次任务记录；
- 日志内容与实际修改和验证结果一致；
- 日志未包含密钥、完整 Prompt 或敏感业务数据；
- 最终汇报提供可定位的工作记录路径。

缺少任一项时，任务不得标记为完成。

### 功能开发完成标准

必须尽量满足：

- 需求已经实现；
- 代码符合现有架构；
- 权限边界未被破坏；
- 关键错误已处理；
- 相关测试已增加；
- 编译或构建通过；
- 相关测试通过；
- 没有提交密钥；
- 没有明显无关改动。

### 缺陷修复完成标准

必须满足：

- 问题可以被解释；
- 根因已经定位；
- 修复针对根因；
- 存在回归测试；
- 测试通过；
- 没有通过关闭校验掩盖问题。

### Agent 功能完成标准

必须满足：

- 工具权限明确；
- 工具输入输出结构化；
- 用户身份不可伪造；
- 写操作经过确认；
- 高风险操作经过审批；
- 工具调用可追踪；
- 失败不会被描述为成功；
- 存在基本评测用例。

---

## 18. 最终输出格式

完成开发任务后，推荐按以下格式汇报：

```text
完成内容

- 实现了退款资格检查接口。
- 增加了订单归属校验。
- 增加了退款申请幂等处理。
- 增加了相关单元测试。

主要变更

- backend/.../RefundApplicationService.java
- backend/.../RefundController.java
- backend/.../RefundRequestRepository.java
- backend/.../RefundApplicationServiceTest.java

验证结果

- 编译：通过
- 单元测试：通过
- 集成测试：通过
- 前端构建：未涉及

工作记录

- worklogs/2026-07-19_1508_example-task.md

注意事项

- 当前退款金额仍使用模拟规则。
- 尚未接入真实支付退款接口。
```

不得省略未验证事项。

---

## 19. Skill 最终原则

开发 ShopPilot 时始终遵循：

```text
先理解现有系统
→ 再修改代码
→ 用后端约束模型
→ 用工具隔离权限
→ 用状态机约束流程
→ 用确认保护用户
→ 用审批保护高风险操作
→ 用事务保证一致性
→ 用幂等防止重复执行
→ 用测试证明正确性
→ 用工作日志保留开发过程证据
→ 用业务日志保证运行过程可追踪性
```

最终目标不是构建一个“什么都能做”的 Agent，而是构建一个：

> 能理解用户、会调用业务工具、受到严格权限约束、可以安全完成真实业务任务的软件系统。
