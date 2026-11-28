# 运维手册

本文件记录**长期运营**需要的操作入口与刻意保留的风险。设计依据见 `docs/adr/`，
其中全库重渲染来自 ADR-0003，媒体直出来自 ADR-0005，结构化并发预览参数来自 ADR-0018。

## 运行环境要求

本服务基于 Java 25 编译并使用了结构化并发预览特性（`StructuredTaskScope`，JEP 505，见 ADR-0018）。
生产环境通过 `java -jar` 直接启动打包产物时**必须携带 `--enable-preview`**：

```bash
java --enable-preview -jar build/libs/cms-server-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

Gradle 构建任务（`compileJava`、`test`、`mediaHeapUploadTest`、`bootRun`）已在 `build.gradle.kts` 中自动配置 `--enable-preview`。

## 全库重渲染：`--rerender-all`

净化白名单或媒体语法变更后，存量 `body_html` 不会自动跟着变。用启动参数触发一次性重写：

```bash
CMS_SUPER_ADMIN_PASSWORD='...' ./gradlew bootRun --args='--rerender-all'
# 或
CMS_SUPER_ADMIN_PASSWORD='...' java --enable-preview -jar build/libs/cms-server-0.0.1-SNAPSHOT.jar --rerender-all
```

- 对 `article_revision` 与 `published_version` 的每一行重新渲染并净化 `body_markdown`，
  只写回确实变化的 `body_html`；不推进版本、不改审核状态、不写审核留痕。
- 幂等：同一份 Markdown 连续渲染两次结果相同，第二次运行更新 0 行。
- 完成后进程关闭上下文并以 0 退出；失败时启动异常、退出码非 0。
- 刻意**没有 HTTP 接口**：全库重写不能因为一次误调用就发生在运行中的服务上。
- 正文里的 `media://<id>` 占位保持原样，不会被写成绝对地址。

## 暴露面与日志

- Actuator 只暴露 `/actuator/health`；`metrics`、`env`、`configprops` 不可达。
- 健康检查只回 `status`，组件名与连接信息不对公网展示（`show-details: never`）。
- 生产档（`--spring.profiles.active=prod`）显式关闭 SQL 语句与参数绑定日志，
  也不配置日志文件；日志由部署环境的标准输出收集。
- 默认档与生产档都不记录请求正文、密码、密码散列或签名类机密。
  SQL 与参数绑定日志只允许出现在 `application-dev.yml`。

## 搜索引擎提交

文章立即发布、预约到点和撤回都会在原数据库事务中写入
`search_submission_outbox`。后台轮询只负责已提交事务的 HTTP 发送，发布请求不会等待
搜索引擎响应。不同引擎各自拥有独立 outbox 行、状态和重试次数；同一文章同一引擎按
版本顺序发送，避免旧的重试覆盖新的撤回状态。

先在站点配置中设置 `sitePublicBaseUrl`。随后通过只在部署环境持有的配置文件或环境变量
启用目标引擎：

```yaml
cms:
  search-submission:
    engines:
      baidu:
        enabled: true
        sites:
          news-site:
            enabled: true
            settings:
              token: ${BAIDU_NEWS_SITE_TOKEN}
      indexnow:
        enabled: true
        sites:
          news-site:
            enabled: true
            settings:
              key: ${INDEXNOW_NEWS_SITE_KEY}
              key-location: https://news.example.com/indexnow-key.txt
      google-sitemap:
        enabled: true
        sites:
          news-site:
            enabled: true
            settings:
              access-token: ${GOOGLE_SEARCH_CONSOLE_ACCESS_TOKEN}
```

- 百度 Token 来自百度搜索资源平台；未配置 `site-url` 时使用文章公开 URL 的 origin。
- IndexNow Key 必须同时部署为站点可公开访问的 UTF-8 文本文件；`key-location` 可留空，
  这时 Key 文件需位于站点根目录 `/{key}.txt`。
- Google 使用 Search Console Sitemap API；Bearer Token 必须由具备对应站点权限的 OAuth
  方式生成。未配置时 `site-property-url` 和 `sitemap-url` 分别取公开 origin 的根 URL 与
  `/sitemap.xml`。
- `*` 可作为明确的全站配置键，但不要为多个站点复用百度 Token、IndexNow Key 或 Google
  OAuth 权限，除非对应平台确实允许。
- 密钥只允许进入启动配置或密钥服务，不能进入站点公开配置、前端 bundle、URL 日志或
  `last_message`。配置对象的 `toString()` 已脱敏。

`429`、超时和 `5xx` 采用有界指数退避；鉴权错误、非法 URL 和平台拒绝是终态失败。
HTTP `2xx/202` 只表示平台接收，不保证内容最终被收录。后台行为由
`CMS_SEARCH_SUBMISSION_POLLING_ENABLED`、批量大小、并发数、超时和重试环境变量控制。

## dev 演示数据

```bash
docker compose -f docker-compose.dev.yml up -d
./gradlew bootRun --args='--spring.profiles.active=dev'
```

`dev` profile 会灌入：

- 一个平台超管（`SuperAdminBootstrap`，口令默认值见 `application-dev.yml`）；
- 两个站点 `demo-news`、`demo-travel`，每站两个栏目、五篇已上线文章、三个标签；
- 每站一张真实落在本地存储根目录的演示图片，文章封面与正文都引用它；
- 演示编辑 `demo-editor` 与演示审核人 `demo-auditor`，在两站分别持有 EDITOR / AUDITOR。

重复启动不会重复灌入；生产 profile 不加载种子，也不会创建这些账号。测试不依赖这些数据，
各自携带最小前置。

## 三条刻意保留的运维风险

以下三条是设计接受的代价，不是缺陷。不要在后续改动里"顺手修掉"。

### 1. 媒体文件对知道 URL 的人永久可取

媒体由 nginx 直出，不签名、不鉴权、不做应用层流式接口。任何拿到地址的人都能取到文件，
**包括未发布与已撤回内容的配图**。唯一防线是不可猜的文件名（`{siteCode}/{yyyyMM}/{uuid}.{ext}`）
与 nginx 的 `autoindex off`。见 ADR-0005、`PublicMediaUrls` 与 `docker/nginx.conf`。

### 2. 修改已发布文章的 slug 会让旧链接直接 404

永久链接由 slug 定位，发布后允许修改；本期**不做 301、不保留 slug 历史**。
编辑已上线文章的 slug 等于主动断链，需要在发布前核对分享出去的地址。
见 `Article#revise` 的注记。

### 3. 站点未配置媒体访问前缀时前台会裂图

`mediaAccessPrefix` 缺失时，正文里的 `media://` 占位原样输出，并记一条 WARN 日志；
不裁内容、不返回 503、不伪造绝对地址。表现为前台裂图——这是可见、可查的故障，
而不是被悄悄藏起来。见 ADR-0005 与 `PublicMediaUrls`。
