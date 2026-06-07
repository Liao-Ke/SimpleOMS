# 问题追踪：GitHub + Multica 执行层

GitHub Issues 是本仓库需求、缺陷和 PRD 的事实来源。GitHub issue 操作优先使用 `gh` CLI。

Multica 作为 agent 执行层使用。只有当 GitHub issue 已经完成 triage，且需求足够明确时，才交给 Multica agent 执行。

## 约定

- 创建 GitHub issue：`gh issue create --title "..." --body "..."`
- 查看 GitHub issue：`gh issue view <number> --comments`
- 添加 label：`gh issue edit <number> --add-label "..."`
- 关闭 GitHub issue：`gh issue close <number> --comment "..."`
- 只有 issue 已经足够明确、可交给 agent 独立执行时，才添加 `multica:ready-for-agent`。
- 创建或关联 Multica issue 后，必须双向记录关联关系：
  - GitHub issue 正文或评论中记录：`Multica: MUL-123`
  - Multica issue 正文中记录：`GitHub: #42`
- GitHub label 不用于同步 Multica 的运行状态，例如 `in_progress`、`in_review`、`done`、`blocked`。
- PR 的分支名、标题或正文应包含 Multica issue key，便于 Multica 自动关联：
  - 分支名：`codex/MUL-123-short-description`
  - PR 标题：`MUL-123: short description`
  - PR 正文：同时包含 `Closes #42` 和 `Closes MUL-123`

## 当 skill 要求“发布到 issue tracker”

创建 GitHub issue。

## 当 skill 要求“获取相关 ticket”

执行 `gh issue view <number> --comments`。
