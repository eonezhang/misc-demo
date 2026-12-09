# @cms/markdown-html-convertor

独立的 Node.js TypeScript ESM 包，用于 Markdown 与安全 HTML 之间的同步、双向转换。支持 CommonMark、GFM、CMS 媒体语法和可组合扩展规则，不依赖 React 或浏览器 DOM，也不读写文件或发起网络请求。

## 环境与安装

要求 Node.js 24 或更高版本。

```sh
npm install @cms/markdown-html-convertor
```

在本仓库内开发：

```sh
cd cms-server/markdown-html-convertor
npm install
```

## 快速开始

```ts
import { createConverter, mediaBlockRule } from '@cms/markdown-html-convertor'

const converter = createConverter({
  rules: [mediaBlockRule()],
})

converter.markdownToHtml('#media:video:1234')
// <video controls preload="metadata" src="media://1234"></video>

converter.htmlToMarkdown('<video src="media://1234"></video>')
// #media:video:1234
```

`createConverter()` 返回一个可复用的冻结实例。规则与净化配置在创建时固定；每次转换都是同步调用，输入和输出均为字符串。非字符串输入会抛出 `TypeError`。

不传 `rules` 时，转换器支持标准 Markdown/GFM 内容；自定义媒体与 directive 语法需要显式注册对应规则。

## 公开接口

```ts
function createConverter(options?: {
  rules?: readonly ConversionRule[]
  remarkPlugins?: PluggableList
  rehypePlugins?: PluggableList
  sanitize?: Schema
}): Converter

interface Converter {
  markdownToHtml(markdown: string): string
  htmlToMarkdown(html: string): string
}
```

- `rules`：按注册顺序应用的转换规则。名称、块前缀、directive 名称或目标 HTML 标签冲突时，创建转换器会立即失败。
- `remarkPlugins` / `rehypePlugins`：额外的 unified 插件，用于保留底层 AST 扩展能力。
- `sanitize`：对默认安全 schema 的扩展。新增标签、属性或协议必须在这里显式允许。

包入口还导出 `markdownBlockRule()`、`directiveBlockRule()`、`mediaBlockRule()`、`cmsDirectiveRule()`，以及规则、HAST、mdast 和 unified 的相关 TypeScript 类型。

## 内置媒体规则

### `#media` 单行块

`mediaBlockRule()` 支持以下语法，必须独立占一行：

```md
#media:video:1234
#media:audio:5678
```

分别生成：

```html
<video controls preload="metadata" src="media://1234"></video>
<audio controls preload="metadata" src="media://5678"></audio>
```

媒体 ID 必须是不以 `0` 开头的正整数字符串。空 ID、非数字、`0`、负数、尾随内容、额外字段和行内媒体语法均不会触发规则；无效输入保留为普通 Markdown 文本。普通标题、代码块和行内代码中的 `#media` 也不会被转换。

支持的 `<video>` / `<audio>` 元素使用 `media://<positive-id>` URL，并可恢复为对应的 `#media` 行。无法可靠保留的额外 HTML 属性不会被静默假定为可无损往返。

### CMS 旧式 directive

`cmsDirectiveRule()` 返回 video 和 audio 两条规则，因此使用展开语法注册：

```ts
import { createConverter, cmsDirectiveRule } from '@cms/markdown-html-convertor'

const converter = createConverter({
  rules: [...cmsDirectiveRule()],
})

converter.markdownToHtml(':::video{123 poster=456}:::')
// <video controls preload="metadata" src="media://123" poster="media://456"></video>

converter.htmlToMarkdown(
  '<video src="media://123" poster="media://456"></video>',
)
// :::video{123 poster=456}:::
```

支持的输入形式：

```md
:::video{123}:::
:::video{123 poster=456}:::
:::video{123 cover=456}:::
:::audio{123}:::
```

`poster` 和 `cover` 仅用于 video，值必须是正整数媒体 ID。反向序列化统一使用 `poster`。此可选 preset 不会自动启用，也不改变默认的 `#media` 语法。

### 媒体图片

HTML 转 Markdown 默认识别使用 `media://<positive-id>` 的图片，并保留 `alt` 与 `title`：

```ts
const converter = createConverter()

converter.htmlToMarkdown('<img src="media://123" alt="Cover" title="Hero">')
// ![Cover](media://123 "Hero")
```

## 自定义单行块规则

`markdownBlockRule()` 将字段定义编译为真正的 micromark 与 mdast 扩展，而不是转换前字符串替换。

以下示例新增 `@callout:<tone>:<id>`：

```ts
import { createConverter, markdownBlockRule } from '@cms/markdown-html-convertor'

const callout = markdownBlockRule({
  name: 'callout',
  prefix: '@callout',
  fields: ['tone', 'id'],
  tagNames: ['aside'],
  validate: values =>
    ['info', 'warning'].includes(values.tone) && /^\d+$/.test(values.id),
  toHtml: ({ values }) => ({
    type: 'element',
    tagName: 'aside',
    properties: {
      className: [`callout-${values.tone}`],
      dataId: values.id,
    },
    children: [],
  }),
  fromHtml: element => {
    if (
      element.tagName !== 'aside' ||
      typeof element.properties.dataId !== 'string'
    ) {
      return undefined
    }

    return {
      values: { tone: 'info', id: element.properties.dataId },
    }
  },
})

const converter = createConverter({
  rules: [callout],
  sanitize: {
    tagNames: ['aside'],
    attributes: { aside: ['className', 'dataId'] },
  },
})

converter.markdownToHtml('@callout:info:42')
// <aside class="callout-info" data-id="42"></aside>
```

`separator` 默认为 `:`，可指定为单个标点字符。每条规则至少定义一个字段，并提供 `toHtml()`、`fromHtml()` 和目标 `tagNames`。未匹配或校验失败的块按普通 Markdown 处理。

HAST 属性使用 property 名称，例如 `className` 和 `dataId`；序列化后分别对应 HTML 的 `class` 和 `data-id`。

## 自定义 directive 规则

`directiveBlockRule()` 复用标准 directive 语法，同时支持：

```md
::notice{tone=info}

:::notice{tone=info}
容器中的 **Markdown** 正文。
:::
```

```ts
import { createConverter, directiveBlockRule } from '@cms/markdown-html-convertor'

const notice = directiveBlockRule({
  name: 'notice',
  directive: 'notice',
  tagNames: ['aside'],
  validate: block => block.attributes.tone === 'info',
  toHtml: () => ({
    type: 'element',
    tagName: 'aside',
    properties: { className: ['notice'] },
    children: [],
  }),
  fromHtml: element => {
    if (element.tagName !== 'aside') return undefined
    return {
      name: 'notice',
      attributes: { tone: 'info' },
      children: [],
    }
  },
})

const converter = createConverter({
  rules: [notice],
  sanitize: {
    tagNames: ['aside'],
    attributes: { aside: ['className'] },
  },
})
```

`toHtml()` 返回 HAST `Element` 或 `ElementContent[]`。对于容器 directive，若返回的元素没有子节点，转换器会把容器正文转换后放入该元素；显式提供子节点时则保留这些子节点。

`fromHtml()` 可返回 container 或 leaf block。container 未提供正文时，转换器会读取原 HTML 元素的内容；leaf 应设置 `type: 'leafDirective'`，其子节点为 phrasing 内容。未知名称或校验失败的 directive 保留原始 Markdown，不会输出未净化 HTML。

包还提供两个小型辅助函数：

- `element(tagName, properties?, children?)`：创建 HAST 元素。
- `positiveInteger(value)`：校验正整数字符串。

## 安全与往返边界

Markdown 转 HTML 的最终结果始终经过 `rehype-sanitize`，包括自定义 renderer 生成的内容。默认配置允许常规段落、标题、列表、引用、代码、表格、链接、图片及受控 media/video/audio 属性，并过滤：

- `script`、`iframe` 等未允许标签；
- `onerror` 等事件处理器；
- `javascript:` 等危险 URL；
- 未显式允许的自定义标签和属性。

`sanitize` 是对默认配置的扩展，不会禁用净化层。规则与嵌套净化配置会在创建时复制并冻结，之后修改原对象不会改变转换器行为。

HTML 转 Markdown 是规范化转换，而非源格式还原：不支持的 HTML 使用默认 `hast-util-to-mdast` 行为，任意 HTML 属性、空白和原始排版均不保证无损往返。

## 开发与验证

```sh
npm test -- --run
npm run typecheck
npm run build
```

- 测试使用 Vitest Node 环境，通过公开 converter 接口验证行为。
- `npm run build` 使用 tsup 生成 `dist/index.js`、sourcemap 和 `dist/index.d.ts`。
- `npm run clean` 删除构建产物。

包入口仅暴露转换器、规则工厂和公开类型，内部 AST 流水线不属于公开接口。
