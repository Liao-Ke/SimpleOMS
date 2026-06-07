# SimpleOMS — 轻量级订单管理系统

基于 Spring Boot + Vue 3 的轻量级 Web 订单管理系统，支持用户登录、订单 CRUD、状态流转与数据隔离。

## 技术栈

| 层级   | 技术                                      |
| ------ | ----------------------------------------- |
| 后端   | Spring Boot 3.4 + Java 17 + JPA + Maven   |
| 认证   | Sa-Token（token 存 Redis）                |
| 数据库 | MySQL 8.0                                 |
| 缓存   | Redis 7                                   |
| 前端   | Vue 3 + Vite + TypeScript + TDesign       |

## 快速开始

### 1. 启动基础设施

```bash
docker compose up -d
# 或
podman-compose up -d
```

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

后端运行于 `http://localhost:8080`。

### 3. 启动前端

```bash
cd frontend
pnpm install
pnpm dev
```

前端运行于 `http://localhost:5173`。

### 4. 登录

| 用户名 | 密码   |
| ------ | ------ |
| admin  | 123456 |
| user1  | 123456 |

## 项目结构

```
SimpleOMS/
├── backend/            # Spring Boot 后端
├── frontend/           # Vue 3 前端
├── docs/               # 设计文档、API 文档、测试文档
└── docker-compose.yml  # MySQL + Redis
```

## 当前功能

- 用户登录/退出
- 产品列表查询
- 订单新增、编辑、删除、查询（分页筛选）
- 订单状态流转（待处理 → 已完成/已取消）
- 用户级数据隔离
- 订单单价快照

## 许可证

MIT
