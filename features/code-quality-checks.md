# 代码质量检查

## 目标

建立提交前快速检查、推送前全量检查和 CI 合并门禁的质量体系，覆盖前端 lint/格式/类型/构建与后端测试/静态分析，同时不改变业务 API 和数据库结构。

## 修改范围

- 根目录新增 pnpm 质量入口、Husky 钩子、lint-staged 和 Prettier 配置。
- 前端新增 ESLint flat config、Prettier 脚本、类型检查脚本和质量检查脚本。
- 后端 Maven `verify` 阶段新增 Checkstyle、PMD 和 SpotBugs。
- 新增 GitHub Actions 工作流 `.github/workflows/quality.yml`。
- 更新 README，并记录本功能说明。

## 核心实现

- `pnpm run quality` 串行执行前端 `quality` 与后端 `verify`。
- `pre-commit` 运行 `pnpm exec lint-staged`，只处理 staged 文件，避免提交时做全量慢检查。
- `pre-push` 运行完整 `pnpm run quality`，在推送前暴露前后端质量问题。
- 前端 ESLint 启用 Vue + TypeScript typed lint，保留类型安全、未使用变量、显式 `any`、不安全赋值和 Vue 风险规则。
- 前端 Prettier 使用单引号、无分号和 100 列行宽，并完成一次格式基线化。
- 后端 Checkstyle 先启用未使用导入、单顶层类、文件名和末尾换行等低噪声规则。
- 后端 PMD 先启用空 catch、字符串比较、对象比较、资源关闭和未使用私有方法等缺陷导向规则。
- SpotBugs 以 `High` 阈值接入，并预留 suppression 文件记录后续确认过的框架误报。

## 影响范围

- 开发者提交前会自动格式化 staged 文件并执行前端快速 lint。
- 开发者推送前会执行完整前端质量检查和后端 Maven `verify`。
- CI 会在 push 和 pull request 时分别阻断前端质量失败或后端 `verify` 失败。
- 本次未修改业务接口、数据库结构、订单/库存/财务等业务流程。

## 验证方式

- `pnpm install`
- `pnpm --dir frontend install`
- `pnpm run quality`
- `pnpm --dir frontend run build`
- `JAVA_HOME=/home/Lsk/.jdks/dragonwell-17.0.17 /home/Lsk/Jetbrains/apps/intellij-idea-ultimate/plugins/maven/lib/maven3/bin/mvn -f backend/pom.xml -q verify`
- `pnpm exec lint-staged --allow-empty`
- `git status --short`

## 已知限制

- Vite 生产构建的大包 warning 仅提示，不作为本次质量门禁阻断项。
- Checkstyle 暂未禁止星号导入，避免首轮接入产生大范围无业务价值的导入迁移。
- PMD 和 SpotBugs 当前采用低噪声基线规则，后续可在团队适应后逐步收紧。
