# 项目落地页

## 目标

为 SimpleOMS 创建 Kami 设计系统的产品落地页，使用户能在一个页面上了解项目定位、核心能力、设计原则、价格和常见问题。

## 修改范围

- 新增 `docs/index.html`（原 `docs/landing.html`），基于 Kami `landing-page.html` 模板填充内容。
- 新增 `docs/.nojekyll`，禁用 GitHub Pages 的 Jekyll 处理。
- 复用 `docs/images/` 下的五张管理界面截图作为 Gallery 轮播素材。

## 核心实现

- Hero 区域：产品名 SimpleOMS，一句话 tagline，四项技术栈 token 和 GitHub / 快速开始双 CTA。
- Gallery 轮播：登录、订单、产品、库存、应收五张截图，带动画切换和暂停交互，响应 `prefers-reduced-motion`。
- Features 列表：认证与权限、客户管理、商品管理、订单管理、价格与审批、库存管理、财务管理、数据权限，共八项，每项包含名称、诗意副标题和功能描述。
- Principles 网格：快照不可变、库存可追溯、金额后端计算、权限后端校验、单库事务保护、零外部依赖启动，六条设计原则。
- Pricing：免费，MIT 开源，对比同类商业系统数千元/年，强调克隆即用无需注册。
- FAQ：七问覆盖定位对比、适用团队、免费限制、部署方式、多角色、数据安全、后续蓝图。
- Footer：品牌标记（S 字标 + SimpleOMS）搭配 GitHub、License、Issues 和 README 链接，以一条 ethos 签名收尾。
- CSS 完整继承 Kami parchment 设计系统：`#f5f4ed` 底色、`#1B365D` 墨蓝强调色、TsangerJinKai02 衬线体、响应式 880px/480px 断点。

## 影响范围

- 新增 `docs/index.html` 和 `docs/.nojekyll`，不改变前后端业务代码。
- 截图沿用已有 `docs/images/readme-*.png`，不新增图片资源。
- canonical 和 og:url 指向 `https://liao-ke.github.io/SimpleOMS/`。

## 验证方式

- `python3 scripts/build.py landing-page` 通过验证。
- `grep -n '{{' docs/index.html` 确认无遗留模板占位符。
- 部署到 GitHub Pages：仓库 Settings → Pages → Source: main, `/docs`。

## 已知限制

- 无项目 logo，footer 使用 CSS 纯色 S 字标替代。
- 仅中文单语版本，未配置多语言 hreflang 和 companion files。
- 截图来自 1440×900 桌面视口，在更低分辨率下图片细节可能不清晰。
