# 07: 工作区回归、HTTP 冒烟与交付核对

**What to build:** 在集成分支上做全量验证：三个前端应用的 lint/typecheck/build 回归，启动后端 dev + Next dev + 开发 Nginx，走真实 HTTP 冒烟（首屏正文、metadata/JSON-LD、sitemap、未知站点 404、Host 切换、无阅读数），并核对未触碰的范围与三条保留风险。发现的问题在本工单内修复。

**Blocked by:** 04 (站点布局、SEO 工具与首页模块渲染), 05 (文章详情页与订阅正文遮蔽), 06 (sitemap.xml 与 robots.txt)

**Status:** resolved

## 范围

- [ ] 工作区回归（在 `web-ui`）：
  - `pnpm lint`、`pnpm typecheck`、`pnpm build`。
  - 明确确认 `@cms/portal-ui`（读者 SPA）与 `@cms/admin-ui` 构建通过、业务代码未被改动。
- [ ] HTTP 冒烟（按 `docs/next-portal-plan.md` 阶段 B–D）：
  - 启动后端：优先复用已在运行的 dev Postgres/Redis；用 `./gradlew bootRun --args='--spring.profiles.active=dev'` 起 :38080（若端口/容器状态与 `docker-compose.dev.yml` 注释不一致，以实际可连的 dev 依赖为准，并在 Comments 记录）。
  - 起 Next dev（:3000）与 `docker compose -f docker-compose.dev.yml up -d cms-dev-portal-nginx`（:8082）。
  - `curl -H 'Host: huatian.example.test' http://localhost:8082/`：HTML 含 `<h1>`、真实文章标题/摘要；含 canonical 与 `application/ld+json`（当站点已配置 base）。
  - 取一篇 huatian 已上线文章 slug：HTML 含正文、canonical、JSON-LD；`grep '次阅读'` 为空。
  - `/sitemap.xml` 含首页与文章 URL；`/robots.txt` 指向 sitemap（base 已配置时）。
  - `Host: unknown.example.test` → 404；`Host: demo-news.example.test` 返回对应站点内容（同一 Next 应用）。
  - 直连 `http://localhost:3000/huatian` 与 `/huatian/articles/<slug>` 可访问（localhost 直连放行）。
- [ ] 交付核对：
  - 未改后端、Domain、数据库、Flyway、公开 API 契约、`docker/nginx.conf`、8081 媒体 Nginx、`docker-compose.yml`、端口/镜像版本。
  - 三条保留风险未被“顺手修掉”：媒体 URL 永久可取、改 slug 旧链接 404、未配置媒体前缀时裂图。
  - 默认 profile 不新增 SQL/参数/请求体/密钥日志；`application-dev.yml` 未被扩大。
  - 若补充应用 README（环境变量、dev 命令、构建期 site map 要求），保持简短。
- [ ] 把实际执行的命令与结果写入本工单 Comments；未执行的检查必须标注原因，不得声称通过。

## 验收

- [ ] lint/typecheck/build 全部通过；失败项已修复并复跑。
- [ ] 冒烟证据齐全（命令 + 关键输出）；无法执行的项明确说明。
- [ ] 最终分支只包含本次规格范围内的改动。

## Comments

## Comments

- 已执行 workspace lint/typecheck/build/test：5/5 项目通过，portal-web 65→72 测试；两个 Vite 应用构建未受影响。
- HTTP 冒烟（后端 :38080 + Next :3000 + dev Nginx :8082）：huatian 首页含 h1/真实卡片/canonical/JSON-LD；FREE 详情含正文/canonical/2×JSON-LD；SUBSCRIBED 无正文、有中性提示；sitemap 12 URL、robots 绝对 Sitemap；unknown Host 404；demo-news/demo-travel 正常；无“次阅读”/mock 数据。
- 发现并修复客户端卡片载荷携带 views（01e153c）；code review 后修复 assets 回退图 404、sitemap 首页 lastmod、硬编码标题、重复 helpers、错误边界等（ad568eb + 93b811c）。
- 未验证：文章 ISR 5 分钟实际刷新窗口；浏览器 onError 裂图；media 文件实际 200（dev var/uploads 为空）；format:check 为基线失败，未处理。
