# 发现清单按不可信输入处理，做全量防御性校验

Status: accepted

## 背景

发现清单（`/config/plugins.json`）与 Shell 同源部署，看似"自己人写的配置"。但它决定了 Shell 会去**哪个 origin 加载并执行代码**——一个 `entry` 字段就能让任意 URL 进入 `loadRemote`，随后那批 JS 在宿主页面上下文里运行。

同源部署不等于可信内容：

- 静态托管/CDN 的配置文件可能被误改、被替换、被缓存污染。
- 构建流水线里注入 `MKFE_DEPLOY_URL` 的环节出错，会把 entry 写向错误环境。
- 任何能改 `/config/plugins.json` 的人，等价于能在宿主页面执行任意 JS——这是本系统最高的权限点。

因此清单是**边界输入**，不是内部数据。

## 决策

清单全部字段做显式校验，任何不合格即整份拒绝。校验分四层：

**1. 结构层**：`schemaVersion` 必须精确等于 `DISCOVERY_SCHEMA_VERSION`（当前 `1`）；`revision` 非空且 ≤128 字符；`plugins` 必须是数组。

**2. 标识层**：`id` 匹配 `^[a-z][a-z0-9-]{0,63}$`；`version` 是合法 semver；`dependencies[].id` 与 `range` 同样校验；重复 ID 拒绝。

**3. 兼容层**：`kernelApi` 必须是合法 semver range，且 `satisfies(KERNEL_API_VERSION, range)` 为真，否则 `VERSION_INCOMPATIBLE`。

**4. URL 层**（`validateEntryUrl`）——这是防御重心：

| 检查 | 拒绝原因 |
| --- | --- |
| 含反斜杠 | `backslash not allowed` |
| 以 `//` 开头 | 协议相对 URL |
| 匹配 `/%2e\|%2f\|%5c/i` | 编码后的路径穿越 |
| 无法被 `new URL()` 解析 | `unparseable URL` |
| 协议不是 http/https | 禁止 `javascript:`、`data:`、`file:` |
| 含 `username` 或 `password` | userinfo 注入 |
| `pathname` 含 `..` | 明文路径穿越 |
| origin 既非当前 origin 也不在 `trustedOrigins` | 不受信任的源 |
| `pathname` 不以 `mf-manifest.json` 结尾 | 防止 entry 指向任意脚本 |

拒绝时用 `redactUrl` 截断到 160 字符，避免超长 URL 灌入日志或 UI。

实现：`packages/kernel/src/manifest.ts`。

## 否决的备选

**信任同源清单，只校验结构**：把"能改配置文件"和"能在宿主执行代码"画上等号。CDN 误配置或流水线注入错误会直接变成代码执行事故。

**只校验 origin，不校验路径**：`https://trusted.example.com/anything.js` 会被接受，等于信任整个 origin 的任意路径。限制必须以 `mf-manifest.json` 结尾，强制走 MF 的 manifest 协议而非任意脚本。

**用正则白名单匹配完整 URL**：URL 归一化规则极多（大小写、默认端口、点段、百分号编码），正则总会漏。先 `new URL()` 归一化，再对归一化结果逐项检查，是唯一可靠顺序。

**校验失败时跳过该插件、保留其余**：与 [ADR-0003](0003-topology-before-code.md) 同理由——清单是部署一致性快照，坏条目说明发布流程已失效。

**在 `activate` 时才校验 entry**：加载已经发生，代码可能已经执行。校验必须在 `loadRemote` 之前。

## 后果

**收益**

- 清单成为一道明确的信任边界：通过校验的 entry 一定在当前 origin 或显式白名单 origin 上，一定指向 MF manifest。
- 每类拒绝都有独立 reason 文本，事故排查能直接定位是哪个字段、哪种手法。
- 校验是同步纯函数，可在任何环境单测（`contracts.test.ts` / `kernel.test.ts` 覆盖）。

**代价**

- **合法的边缘 URL 会被误拒**。例如带默认端口 `:443` 的 URL、指向本地文件系统的开发 URL、需要 query 参数的 CDN 地址。当前用精确 origin 比较，不含端口归一化之外的处理。
- `trustedOrigins` 必须精确匹配，不支持通配符。多环境（dev/staging/prod）共用一份构建产物时需要显式列出全部 origin。
- 同上：一个坏字段拒绝整份清单，全站不可用。
- 这份校验保护的是"加载哪个 URL"，**不保护加载到的代码内容**。没有 SRI、没有签名验证，也没有 JS 沙箱。见 [known-gaps.md](../design/known-gaps.md) 与 [isolation-and-sharing.md](../design/isolation-and-sharing.md)。

## 重新评估条件

- 需要支持通配符或子域信任：精确匹配的语义会变复杂，需要单独定义（`*.example.com` 是否包含 `a.b.example.com`）。
- 需要清单来自跨域而非同源：当前假设同源，`cache: 'no-store'` 的语义也要随之复查。
- 需要验证代码完整性（SRI / 签名）：这是校验层之外的新能力，必须新增 ADR——它会改变"什么是可信插件"的定义。

## 相关

- 实现：`packages/kernel/src/manifest.ts`、`packages/contracts/src/discovery.ts`
- 设计：[architecture.md](../design/architecture.md)、[isolation-and-sharing.md](../design/isolation-and-sharing.md)
- 契约细节：[contracts.md](../design/contracts.md)
- 部署侧约束：[deployment.md](../deployment.md)