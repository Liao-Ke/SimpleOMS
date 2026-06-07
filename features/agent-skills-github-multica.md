# Agent skills GitHub 与 Multica 协作配置

## 目标

为 Matt Pocock engineering skills 补充本仓库的 issue tracker、triage label 和领域文档读取约定，并明确 GitHub Issues 与 Multica 的协作边界。

## 修改范围

- 在 `AGENTS.md` 中新增 `Agent skills` 配置块。
- 新增 `docs/agents/issue-tracker.md`，说明 GitHub Issues 作为事实来源、Multica 作为 agent 执行层的协作方式。
- 新增 `docs/agents/triage-labels.md`，记录 skills 标准 triage 角色到本仓库 GitHub label 的映射。
- 新增 `docs/agents/domain.md`，记录 single-context 领域文档读取规则。

## 核心实现

- 保留 GitHub Issues 作为需求、缺陷和 PRD 的正式 issue tracker。
- 使用 `multica:ready-for-agent` 表示 GitHub issue 已完成 triage，可交给 Multica agent 执行。
- 通过 GitHub issue 与 Multica issue 双向记录编号，保持任务追溯。
- 将 Multica 的运行状态留在 Multica 中维护，避免与 GitHub label 状态混用。

## 影响范围

- 影响后续 `to-issues`、`to-prd`、`triage`、`diagnose`、`tdd`、`improve-codebase-architecture` 等 skills 的仓库上下文读取。
- 不影响后端、前端和基础设施运行逻辑。

## 验证方式

- 已检查 `AGENTS.md` 中原先不存在 `Agent skills` 配置块，新增内容不会覆盖已有配置。
- 已确认新增文档路径位于 `docs/agents/`，符合 skills 的读取约定。

## 已知限制

- 当前配置只记录流程约定，不会自动创建 GitHub label。
- 当前配置不实现 GitHub Issues 与 Multica Issues 的自动双向同步。
