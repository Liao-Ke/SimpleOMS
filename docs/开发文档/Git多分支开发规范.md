# Git 多分支开发规范

| 文档版本 | 修改日期   | 修改人 | 修改说明     |
| -------- | ---------- | ------ | ------------ |
| V1.0     | 2026-06-05 | -      | 初稿         |

---

## 1. 分支模型

采用 **简化版 Git Flow**，只有一个长期分支 `develop` 和临时功能分支，适合小团队协作。

```mermaid
gitGraph
   commit id: "初始化"
   branch develop
   checkout develop
   commit id: "基础配置"
   branch feature/backend-core
   checkout feature/backend-core
   commit id: "用户认证"
   commit id: "订单CRUD"
   checkout develop
   merge feature/backend-core
   branch feature/frontend-core
   checkout feature/frontend-core
   commit id: "登录页"
   commit id: "订单列表"
   checkout develop
   merge feature/frontend-core
   checkout main
   merge develop tag: "v1.0.0"
```

| 分支 | 用途 | 来源 | 合并至 | 存活时间 |
|------|------|------|--------|----------|
| `main` | 生产就绪，只接受合并 | — | — | 永久 |
| `develop` | 开发主线，日常集成 | — | `main` | 永久 |
| `feature/*` | 功能开发 | `develop` | `develop` | 功能完成后删除 |
| `bugfix/*` | Bug 修复 | `develop` | `develop` | 修复完成后删除 |
| `hotfix/*` | 紧急生产修复 | `main` | `main` + `develop` | 修复完成后删除 |
| `release/*` | 发布准备（可选） | `develop` | `main` + `develop` | 发布完成后删除 |

---

## 2. 分支命名规范

```
<类型>/<模块>-<简述>
```

| 类型 | 格式 | 示例 |
|------|------|------|
| 功能 | `feature/模块-简述` | `feature/backend-auth-login` |
| 修复 | `bugfix/模块-简述` | `bugfix/order-status-409` |
| 紧急 | `hotfix/模块-简述` | `hotfix/login-bcrypt-null` |
| 发布 | `release/v版本号` | `release/v1.0.0` |

**规则**：
- 全部小写，单词间用连字符 `-` 连接
- 简述部分尽量简短（2-4 个单词）
- 禁止使用中文空格

---

## 3. Git 提交规范

采用 **Conventional Commits** 规范：

```
<type>(<scope>): <subject>
```

### 3.1 Type 类型

| type | 说明 |
|------|------|
| `feat` | 新功能 |
| `fix` | Bug 修复 |
| `docs` | 文档更新 |
| `style` | 代码格式（不影响功能） |
| `refactor` | 重构（非新功能也非修复） |
| `test` | 测试相关 |
| `chore` | 构建/工具/依赖变更 |
| `perf` | 性能优化 |

### 3.2 提交示例

```
feat(backend): 实现用户登录认证接口
feat(backend): 完成订单 CRUD 及状态流转
feat(frontend): 添加登录页及订单列表页
fix(order): 修复待处理订单状态变更409错误
docs(git): 添加多分支开发规范文档
chore(infra): 添加 MySQL + Redis Docker Compose 配置
```

### 3.3 规则

- **`subject` 必须使用中文描述**，专业术语（如 CRUD、JWT、CORS、BCrypt、API、MySQL、Redis 等）可使用英文
- 以句号结尾不是必需的
- 一次提交只做一件事
- 禁止提交包含调试代码、打印日志或注释掉的代码

---

## 4. 开发工作流

### 4.1 开始新功能

```bash
# 1. 切换到 develop 并拉取最新
git checkout develop
git pull origin develop

# 2. 创建功能分支
git checkout -b feature/backend-auth-login

# 3. 开发并提交
git add .
git commit -m "feat(backend): 实现用户登录认证接口"

# 4. 推送到远程
git push origin feature/backend-auth-login
```

### 4.2 完成功能

1. 确保所有提交已推送
2. 在 GitHub/GitLab 上创建 Merge Request，目标分支为 `develop`
3. 至少一人 Code Review（本项目可自我审查）
4. MR 合并后，删除远程功能分支
5. 本地执行：
   ```bash
   git checkout develop
   git pull origin develop
   git branch -d feature/backend-auth-login
   ```

---

## 5. 本项目初始分支规划

对应之前确定的开发阶段，分配以下功能分支：

| 阶段 | 分支名 | 内容 |
|------|--------|------|
| 基础设施 | `feature/infra-docker-compose` | MySQL + Redis 容器编排 |
| 后端开发 | `feature/backend-core` | 实体、仓库、服务、控制器、认证、配置 |
| 前端开发 | `feature/frontend-core` | 路由、状态管理、登录页、订单列表、弹窗 |

> 三个阶段按顺序开发，后续阶段基于前一个阶段合并后的 `develop` 创建分支。

---

## 6. 其他约定

### 6.1 合并策略

```bash
# 使用 --no-ff 保留分支历史痕迹
git merge --no-ff feature/backend-core
```

### 6.2 禁止事项

- 禁止直接向 `main` 或 `develop` 分支提交
- 禁止使用 `git push --force`（除非在自己的功能分支且确认无人协作）
- 禁止提交密钥、密码等敏感信息

### 6.3 冲突处理

1. 合并前先从目标分支拉取最新代码
2. 本地解决冲突后重新测试
3. 冲突解决后重新推送，更新 MR

### 6.4 Tag 规范

版本发布时在 `main` 分支打 Tag：

```bash
git tag -a v1.0.0 -m "订单管理系统首个可用版本"
git push origin v1.0.0
```

Tag 命名遵循语义化版本：`v主版本.次版本.修订版本`

---

## 7. 快速参考

| 操作 | 命令 |
|------|------|
| 创建功能分支 | `git checkout -b feature/模块-描述 develop` |
| 提交代码 | `git add . && git commit -m "feat(scope): 描述"` |
| 推送分支 | `git push origin feature/模块-描述` |
| 同步 develop | `git checkout develop && git pull` |
| 删除本地分支 | `git branch -d feature/模块-描述` |
| 查看分支 | `git branch -a` |

---

**文档审批**  
| 角色     | 签字 | 日期 |
| -------- | ---- | ---- |
| 开发负责 |      |      |
