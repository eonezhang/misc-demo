# @cms/portal-web — 静态 SEO 前台

这是同一个 Site 的**公开只读视图**的静态渲染载体，与读者 SPA `@cms/portal-ui` 并存，不替代它。它把后端已有的公开 API 数据渲染成爬虫可读的首屏 HTML：首页、文章详情、`sitemap.xml`、`robots.txt`、metadata 与 JSON-LD。

开发时所有子域名都指向同一个 Next 应用，由应用根据 `Host` 决定属于哪个 Site。

## 前置条件

- Node >= 24、pnpm 12.4.2（workspace 根声明）
- 后端 dev 服务运行在 `http://localhost:38080`
- dev 用 Postgres / Redis 可用
- Docker 可用（用于开发用通配 Nginx `:8082`）

## 1. 启动后端

在仓库根目录：

```bash
docker compose -f docker-compose.dev.yml up -d

# 若 Postgres/Redis 使用 compose 声明的 5433 / 6380 映射：
POSTGRES_URL=jdbc:postgresql://localhost:5433/cms_dev REDIS_PORT=6380 \
  ./gradlew bootRun --args='--spring.profiles.active=dev'
```

如果本机已有 dev 依赖监听默认的 5432 / 6379，去掉上面两个环境变量即可：

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

`dev` profile 会种入三个演示站点：`huatian`、`demo-news`、`demo-travel`。

## 2. 启动 Next 应用

```bash
cd web-ui
pnpm install
pnpm --filter @cms/portal-web dev        # 监听 3000
```

也可以从 `web-ui` 运行 `pnpm dev:portal-web`，效果相同。

开发环境变量来自已提交的 `.env.development`，无需手动 export：

```text
PORTAL_API_BASE_URL=http://localhost:38080
PORTAL_SITE_MAP={"huatian.example.test":"huatian","demo-news.example.test":"demo-news","demo-travel.example.test":"demo-travel"}
```

`PORTAL_API_BASE_URL` 只在服务端使用，不会进入浏览器 bundle。登录、注册与个人中心是 Portal 自身的 UI 占位路由，账号服务接入点以代码 TODO 标记。

## 3. 启动开发用 Nginx

在仓库根目录（compose 文件所在目录）：

```bash
docker compose -f docker-compose.dev.yml up -d cms-dev-portal-nginx
```

该容器监听宿主机 `8082`，把 `/api/`、`/uploads/` 和 `/` 分别转发到后端、媒体 Nginx 和 Next，并**透传原始 Host**。`/` 还转发 WebSocket Upgrade 头，Next 16 dev 的 HMR 才能连接并完成客户端 hydration。它只用于开发验证；仓库没有生产部署配置。

## 4. 访问

### Host → Site 映射

| Host                       | siteCode      | 站点名   |
| -------------------------- | ------------- | -------- |
| `huatian.example.test`     | `huatian`     | 花田日和 |
| `demo-news.example.test`   | `demo-news`   | 城市观察 |
| `demo-travel.example.test` | `demo-travel` | 慢行地图 |

未知 Host 返回 404。

### curl

```bash
curl -H 'Host: huatian.example.test' http://localhost:8082/
curl -H 'Host: huatian.example.test' http://localhost:8082/articles/early-summer-preview
curl -H 'Host: demo-news.example.test' http://localhost:8082/
curl -H 'Host: huatian.example.test' http://localhost:8082/sitemap.xml
curl -H 'Host: huatian.example.test' http://localhost:8082/robots.txt
```

演示文章：

- `early-summer-preview`（FREE，正文随首屏 HTML 返回）
- `twenty-four-solar-garden`（SUBSCRIBED，只输出摘要与中性提示）

### 浏览器

给 hosts 文件加一行（WSL 为 `/etc/hosts`；若浏览器在 Windows，改 `C:\Windows\System32\drivers\etc\hosts`）：

```text
127.0.0.1 huatian.example.test demo-news.example.test demo-travel.example.test
```

然后打开：

- http://huatian.example.test:8082/
- http://demo-news.example.test:8082/
- http://demo-travel.example.test:8082/

### 不经过 Nginx 的直连

```text
http://localhost:3000/huatian
http://localhost:3000/huatian/articles/early-summer-preview
http://localhost:3000/huatian/sitemap.xml
```

这只是开发便利：`localhost` / `127.0.0.1` 且路径首段是已知 siteCode 时原样放行。页面内的文章链接是站根相对路径 `/articles/...`，直连时点击会 404；完整浏览请走 Nginx + Host。

## 5. 校验命令

```bash
cd web-ui
pnpm --filter @cms/portal-web test
pnpm --filter @cms/portal-web typecheck
PORTAL_SITE_MAP='{"huatian.example.test":"huatian","demo-news.example.test":"demo-news","demo-travel.example.test":"demo-travel"}' \
  PORTAL_API_BASE_URL=http://localhost:38080 \
  pnpm --filter @cms/portal-web build
pnpm --filter @cms/portal-web lint
```

构建会静态读取公开 API，因此运行生产构建前需先启动后端 dev 服务。

## 6. 开发期已知行为

- canonical 与 `og:url` 使用种子配置的 `sitePublicBaseUrl`（如 `https://huatian.example.test`），不是本地访问地址；这是预期行为。
- 种子里的 `mediaAccessPrefix` 是 `https://localhost:8081/uploads`，本地证书或文件缺失时图片可能裂图；封面有 SVG 占位回退。
- `/assets/**` 与 `/favicon.ico` 不参与 Host 重写，这样共享的回退图在所有子域名下都能加载。
- `.env.development` 只在 `next dev` 生效。`next build` / `next start` 需要提供 `PORTAL_SITE_MAP` 和 `PORTAL_API_BASE_URL`；缺少有效站点映射时构建会失败，避免生成无法响应已知 Host 的空产物。站点静态参数在构建期由 site map 生成，新增站点需更新映射并重新构建。
