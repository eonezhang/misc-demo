# 插件开发指南

本指南面向在本框架中开发插件的工程师。插件 = 一个独立构建、独立部署的 Module Federation Remote，通过 `definePlugin` 契约向 Shell 贡献能力。

**先读这个**：本文只写"怎么做"。契约为什么这样设计看 [design/contracts.md](design/contracts.md)，已知的坑与不生效的承诺看 [design/known-gaps.md](design/known-gaps.md)。后者会让你少踩很多静默失败。

## 1. 前置条件

- Node ≥ 24，pnpm ≥ 12
- 先读 `packages/contracts/src/plugin.ts`（契约）与 `packages/plugin-sdk/src/define-plugin.ts`（SDK）
- 参照 `plugins/greeting/`（完整示例，覆盖五类贡献）

## 2. 包结构

```text
plugins/my-plugin/
├── rsbuild.config.ts      # MF Remote 构建配置
├── src/plugin.ts          # 插件定义（唯一 expose：./plugin）
├── src/pages/             # 页面组件
├── src/state/             # Redux slice
├── src/api/               # RTK Query endpoint bundle
├── src/locales/           # 多语言资源
└── src/styles.css         # 插件样式（必须用 [data-plugin] 限定）
```

## 3. 最小可运行插件

```ts
import { definePlugin } from '@micro-kernel-fe/plugin-sdk';
import { MyPage } from './pages/my-page.js';
import './styles.css';

export default definePlugin({
  id: 'my-plugin',
  version: '1.0.0',
  kernelApi: '^1.0.0',
  async activate(context) {
    context.routes.register({ id: 'root', path: 'home', component: MyPage });
    context.navigation.register({ routeId: 'root', labelKey: 'nav.myPlugin' });

    return () => {
      // 停用时调用。框架贡献（reducer/endpoint/i18n）由内核自动撤销，
      // 这里只清理插件自己创建的资源：定时器、订阅、外部连接。
    };
  },
});
```

四件事必须一致，否则激活被拒：

| 项 | 必须 | 不一致的后果 |
| --- | --- | --- |
| `id` | 与清单 `plugins[].id` 相同 | `IDENTITY_MISMATCH` |
| `version` | 与清单 `plugins[].version` 相同 | `IDENTITY_MISMATCH` |
| `kernelApi` | range 满足宿主 `KERNEL_API_VERSION` | 整份清单被拒 |
| remote name | `mkfe-<id>-<version>` | 加载不到模块 |

## 4. 五类贡献

### 4.1 routes

```ts
context.routes.register({ id: 'detail', path: 'detail/:name', component: DetailPage, permission: 'x.read' });
```

- `id` 匹配 `^[a-z][a-z0-9-]{0,63}$`
- `path` **相对**，禁前导 `/`、`..`、`//`、反斜杠、空白
- 最终 URL = `/plugins/<id>/<path>`，无需自己拼
- `id` 在插件内唯一；全局 ID 是 `pluginId:routeId`，跨插件冲突会拒绝激活

### 4.2 navigation

```ts
context.navigation.register({ routeId: 'detail', labelKey: 'nav.detail', order: 20, permission: 'x.read' });
```

> **必须写在对应 `context.routes.register` 之后。** 这不是风格建议，是硬性约束。菜单 URL 在 `navigation.register()` 被调用的瞬间就计算好了；此时若 routes 还没注册，URL 会静默退化为 `/plugins/<id>/<routeId>`，路径参数全部丢失。不报错、不告警。
>
> 详见 [design/known-gaps.md](design/known-gaps.md#gap-b5)。

> **`order` 目前无效。** 菜单顺序 = 插件 ID 字典序 + 插件内注册顺序。别花时间调 `order`，见 [known-gaps B1](design/known-gaps.md#gap-b1)。

### 4.3 state

```ts
export const mySlice = createPluginSlice({ sliceName: 'mine', initialState, reducers: { ... } });

// activate 内
context.state.register({ sliceName: 'mine', slice: mySlice });
```

- 挂载点 `plugins.<pluginId>.<sliceName>`，由 Shell 强制
- 选择器直接按该路径读：`state.plugins.myPlugin.mine`
- 停用时 reducer 与 state 子树一并移除

> **不要** 从插件里 `dispatch` 到别人的 slice。插件拿不到 store，只能拿到自己的 actions。

### 4.4 api

```ts
export const myApi = definePluginApi({
  id: 'my-api',
  endpoints: [
    { name: 'list', path: 'list', providesTag: 'List', keepUnusedDataFor: 60 },
  ],
});

// activate 内
context.api.register({ id: 'my-api', factory: myApi });
```

- 全局名 `mk<MyPlugin>_list`、tag `plugin:my-plugin:List`、URL `/api/plugins/my-plugin/list` **全部由 SDK 派生**，不要手写
- `path` 必须相对（相对 `/api/plugins/<id>/`），含 `..` 或以 `/` 开头会抛错
- `keepUnusedDataFor` 上限 **300 秒**，超出抛错

在组件里用 endpoint，必须经 SDK 的 hooks 注册表：

```ts
import { globalEndpointName, getEndpointHooks } from '@micro-kernel-fe/plugin-sdk';

const NAME = globalEndpointName('my-plugin', 'list');

export function useList() {
  const hooks = getEndpointHooks(NAME);
  if (!hooks) return { isLoading: false };   // 宿主还没注入
  return hooks.useQuery(undefined);
}
```

> `hooks` 为 `null` 通常意味着 `plugin-sdk` 被打包成了两份实例（宿主一份、插件一份）。症状是页面永远"加载中"。见 [design/isolation-and-sharing.md](design/isolation-and-sharing.md#3-为什么-plugin-sdk-必须是-singleton)。

### 4.5 i18n

```ts
context.i18n.register({ resources: { en: { 'nav.myPlugin': 'My Plugin' }, 'zh-CN': { ... } } });
```

- namespace 自动为 `plugin:<pluginId>`，读取用 `t(key, { ns: 'plugin:my-plugin' })`
- 全部 locale 在激活时一次性加载，无需处理异步加载状态
- 停用时整个 namespace 被移除

## 5. 契约规则速查

| 规则 | 说明 |
| --- | --- |
| ID 格式 | `^[a-z][a-z0-9-]{0,63}$` |
| `kernelApi` | 一律用 range（`^1.0.0`）。写精确版本会在宿主 MINOR 升级时自伤 |
| 依赖声明 | `dependencies: [{ id, range }]`；缺失/不满足/成环 → 加载代码前拒绝整份清单 |
| 路由 ID | `pluginId:routeId` 全局唯一，跨插件冲突会拒绝激活 |
| 贡献事务 | 任一步失败整体回滚，已发布 disposer 逆序清理 |
| `requiredPermissions` | **清单里这个字段不生效**，不要依赖它做权限控制。真正生效的是 `route.permission` / `navigation.permission` |

## 6. 命名空间（必须遵守）

| 层 | 规则 | 是否强制 |
| --- | --- | --- |
| 路由 | `/plugins/<id>/**` | 是（校验） |
| Redux | `plugins.<id>.<slice>` | 是（结构决定） |
| RTK | `mk<Id>_<name>` / `plugin:<id>:<tag>` / `/api/plugins/<id>/**` | 是（SDK 派生） |
| i18n | `plugin:<id>` | 是（SDK 派生） |
| CSS | `[data-plugin='<id>']` | **否，靠自觉** |

## 7. 样式

- Remote 只生成 theme / utilities 与自有样式，**不含 preflight**（Shell 独占）
- 用 `source(none)` + 精确 `@source` 列出自己扫描的文件
- **新增页面文件必须同步加 `@source`**，否则该文件的类名不会生成。症状是"样式突然没了"，没有任何警告
- 所有选择器用 `[data-plugin='<id>']` 限定，禁止裸元素选择器（无工具检查，靠自觉）

```css
@import "tailwindcss/theme.css" source(none);
@import "tailwindcss/utilities.css" source(none);

@source "./pages/my-page.tsx";
@source "./pages/detail-page.tsx";

[data-plugin='my-plugin'] .my-card {
  border-radius: var(--mkfe-radius-md, 8px);
}
```

## 8. 常见陷阱

| 陷阱 | 症状 | 原因 |
| --- | --- | --- |
| navigation 写在 routes 之前 | 带参菜单链接丢了 `/:id` | URL 在 register 时刻计算 |
| `order` 调了没用 | 菜单顺序不变 | Shell 不排序 |
| 清单写 `requiredPermissions` | 无任何效果 | 无人消费该字段 |
| `getEndpointHooks` 返回 null | 页面永远"加载中" | `plugin-sdk` 双实例 |
| 新增页面忘了 `@source` | 样式缺失 | Tailwind 未扫描该文件 |
| 事件处理器里抛错 | 点击无反应，错误边界不显示 | 错误边界只捕获渲染期 |
| `activate()` 里启了定时器 | 停用后仍在跑 | 激活超时不取消 `activate()` |
| 用 `context.session` 判长期权限 | 权限变更后不生效 | 它是激活时刻的快照 |

关于错误边界：`PluginErrorBoundary` **只捕获渲染期同步错误**。`activate()` 抛错由内核 catch；事件处理器、`useEffect`、`setTimeout`、`Promise` 里的异常都不会进入边界。这些位置请自行 `try/catch`。

关于 `context.session`：它是**激活时刻的只读快照**。用户登录或权限变更后，Shell 侧导航与路由判断是新的，插件内部的 `context.session.hasPermission()` 仍是旧的。不要用它做长期权限判断。

## 9. 本地开发

```bash
pnpm --filter @micro-kernel-fe/my-plugin dev   # 独立 dev server
pnpm run dev                                    # Shell + 各 Remote
```

端口约定：Shell `:3000`、greeting `:3001`、dependent `:3002`。新插件记得在 `apps/shell/public/config/plugins.json` 里加条目，并把 origin 加入 `trustedOrigins`，否则清单校验会拒绝。

## 10. 测试

| 层级 | 位置 | 说明 |
| --- | --- | --- |
| 单测 | 与源码相邻，`*.test.ts(x)` | Vitest，用 `@micro-kernel-fe/test-support` 的工厂 |
| 集成 | `apps/shell/test/shell-integration.test.tsx` | fake loader + MemoryRouter，验证激活到渲染全链路 |
| E2E | `tests/e2e/*.spec.ts` | Playwright，跑真实生产 preview 三服务 |

插件单测建议用 `createFakeLoader` / `createRecordingPublisher`，不需要真实 MF runtime。

## 11. 发布与回滚

- 版本升级 = 新 remote name（`mkfe-<id>-<newVersion>`）+ 新部署 + 更新清单 `entry`
- 旧版本产物保留，回滚即把 `entry` 指回去
- 改了 `SHARED_DEPENDENCIES` 中的依赖 → 所有 Remote 与 Shell 必须一起重建

完整步骤见 [deployment.md](deployment.md)，版本规则见 [design/compatibility.md](design/compatibility.md)。

## 相关

- [design/contracts.md](design/contracts.md) 冻结契约原文
- [design/known-gaps.md](design/known-gaps.md) 不生效的承诺与已知坑
- [design/contribution-pipeline.md](design/contribution-pipeline.md) `register()` 之后发生了什么
- [design/isolation-and-sharing.md](design/isolation-and-sharing.md) 为什么某些包必须 singleton
- [deployment.md](deployment.md) 构建、发布、回滚