# cms 静态演示站

`cms-server` 前台的纯静态界面演示，双击 `cms-home.html` 即可打开，无构建与后端依赖。

## 页面

| 文件 | 说明 |
|---|---|
| `cms-home.html` | 首页：头条 + 最新发布 / 指定栏目 / 精选三类版式模块 |
| `cms-articles.html` | 文章列表，支持 `?column=<栏目编码>` 过滤 |
| `cms-article.html` | 文章详情，支持 `?slug=<slug>` |
| `cms-explore.html` | 按话题浏览 |
| `cms-tags.html` | 标签聚合页，支持 `?tag=<标签名>` |
| `cms-login.html` | 登录页（不发送请求） |
| `juejin-home.html` | 掘金风格首页：分类导航、文章流、作者榜与热门话题 |
| `juejin-categories.html` | 掘金风格分类文章列表，支持 `?category=<分类>` |
| `juejin-article.html` | 掘金风格文章详情，支持 `?id=<文章编号>` |
| `juejin-topics.html` | 掘金风格话题广场，支持 `?tag=<话题>` |
| `juejin-login.html` | 掘金风格登录页（不发送请求） |

## 说明

- 数据全部内联在 `cms-demo.js`（`window.CMS_DEMO`），字段形状与后端 `PublicHomepageResponse` / `PublicArticleSummaryResponse` 一致。
- 样式令牌与 `mock-ui/theme.css`（ADR-0014）保持同一套命名与取值，亮色/暗色两套均可用，切换按钮在顶栏。
- 页面之间用相对路径互相跳转，整个目录可整体拷贝。
- 掘金风格页面组使用独立的 `juejin-demo.css` / `juejin-demo.js`，不影响原有花田日和演示页面。

## 演示账号（仅用于说明，不可用）

`demo-reader` / `DemoPassword123`
