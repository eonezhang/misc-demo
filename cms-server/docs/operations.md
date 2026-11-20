# 运维手册

本文件记录**长期运营**需要的操作入口与刻意保留的风险。设计依据见 `docs/adr/`，
其中全库重渲染来自 ADR-0003，媒体直出来自 ADR-0005。

## 全库重渲染：`--rerender-all`

净化白名单或媒体语法变更后，存量 `body_html` 不会自动跟着变。用启动参数触发一次性重写：

```bash
CMS_SUPER_ADMIN_PASSWORD='...' ./gradlew bootRun --args='--rerender-all'
# 或
CMS_SUPER_ADMIN_PASSWORD='...' java -jar build/libs/cms-server-0.0.1-SNAPSHOT.jar --rerender-all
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
