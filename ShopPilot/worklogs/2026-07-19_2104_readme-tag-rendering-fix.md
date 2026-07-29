# 工作记录：README 标签渲染修复

| 字段 | 内容 |
| --- | --- |
| 日期 | 2026-07-19 21:04（Asia/Shanghai） |
| 状态 | COMPLETED |
| 类型 | 修复 / 文档 |

## 目标

- 修复 README 中部分标签在非 GitHub 渲染器下显示异常的问题。
- 保留现有导航、提示信息、架构图和界面截图。

## 范围

- 仅修改根目录 `README.md` 的 Markdown 表达方式。
- 不修改应用代码、配置、图片资源或业务文档。

## 完成内容

- 移除顶部 `<div>` 原生 HTML 居中容器，改用标准 Markdown 标题和导航。
- 将 `<p>`、`<img>` 截图布局改为标准 Markdown 表格与图片语法。
- 将 GitHub 专用的 `[!IMPORTANT]`、`[!NOTE]`、`[!WARNING]`、`[!CAUTION]` 提示标签改为兼容性更高的普通引用块和粗体标题。
- 移除 Mermaid 节点中的 `<br/>` HTML 换行，改为单行中文标签。
- 将尖括号自动链接改为显式 Markdown 链接。

## 主要文件

- `README.md`
- `worklogs/2026-07-19_2104_readme-tag-rendering-fix.md`

## 验证结果

| 验证项 | 结果 | 说明 |
| --- | --- | --- |
| 编译/构建 | 未执行 | 仅修改 Markdown 文档 |
| 自动化测试 | 未执行 | 不涉及运行时代码 |
| 标签扫描 | 通过 | README 中已无原生 HTML 标签和 GitHub 专用提示标签 |
| Markdown 静态检查 | 通过 | 代码围栏共 50 个且成对，无行尾空白 |
| Compose 配置 | 通过 | README 涉及的 Compose 基线继续通过 `config --quiet` 验证 |

## 关键决策

- README 优先采用 CommonMark/GFM 均可识别的基础语法，避免依赖特定平台的 HTML 白名单和提示块扩展。
- 截图使用标准 Markdown 表格保持桌面端与移动端并排展示，避免设置 HTML 宽度属性。

## 未完成或风险

- 不同 Markdown 客户端对 Mermaid 的支持仍有差异；不支持 Mermaid 的客户端会显示源码代码块，但不会再显示内嵌 HTML 标签。
