/**
 * 微信正文能接受的样式：只有内联 `style`。`<style>` 标签会被平台整个删掉，
 * `class` 会保留但没有样式表可查，所以这里每一组都是「标签 → style 字符串」。
 *
 * 配色取自 GitHub Light，和 shiki 的 `github-light` 主题同一套色，代码块的
 * 底色和 token 颜色才接得上。
 */

/** 普通正文元素。 */
export const theme = {
  h1: "margin:36px 0 18px;font-size:24px;font-weight:600;line-height:1.4;color:#1a1a1a;",
  h2: "margin:32px 0 16px;font-size:20px;font-weight:600;line-height:1.4;color:#1a1a1a;",
  h3: "margin:24px 0 12px;font-size:17px;font-weight:600;line-height:1.4;color:#1a1a1a;",
  h4: "margin:20px 0 10px;font-size:16px;font-weight:600;line-height:1.4;color:#1a1a1a;",
  h5: "margin:18px 0 8px;font-size:15px;font-weight:600;line-height:1.4;color:#1a1a1a;",
  h6: "margin:16px 0 8px;font-size:14px;font-weight:600;line-height:1.4;color:#57606a;",
  p: "margin:0 0 16px;font-size:16px;line-height:1.75;color:#3f3f3f;letter-spacing:0.5px;",
  blockquote:
    "margin:1.5em 0;padding:12px 16px;border-left:3px solid #d0d7de;background:#f6f8fa;color:#57606a;font-size:15px;line-height:1.7;",
  ul: "margin:0 0 16px;padding-left:24px;",
  ol: "margin:0 0 16px;padding-left:24px;",
  li: "margin:6px 0;font-size:16px;line-height:1.75;color:#3f3f3f;",
  // 表格靠外层滚动容器兜住，否则宽表会把整页撑开
  table: "margin:1.5em 0;border-collapse:collapse;font-size:14px;width:100%;",
  th: "padding:8px 12px;border:1px solid #d0d7de;background:#f6f8fa;font-weight:600;text-align:left;",
  td: "padding:8px 12px;border:1px solid #d0d7de;",
  a: "color:#0969da;text-decoration:none;",
  strong: "font-weight:600;color:#1a1a1a;",
  em: "font-style:italic;",
  del: "text-decoration:line-through;",
  // max-width:100% 是微信里「响应式」的全部含义：srcset 和 picture 都会被删掉
  img: "max-width:100%;height:auto;display:block;margin:1.5em auto;border-radius:6px;",
  codeInline:
    "padding:2px 6px;background:#f6f8fa;border-radius:4px;font-family:Menlo,Consolas,'Courier New',monospace;font-size:14px;color:#cf222e;",
} as const;

/**
 * 代码窗口：外层包住标题栏和 pre。
 *
 * 配色跟 shiki 的 `one-dark-pro` 主题配套：底色 #282c34 由 shiki 写在 pre 上，
 * 这里只补它不管的部分（圆角、内边距、圆点）。圆点直接浮在代码背景上方，
 * 不单独画一条标题栏 —— 外面那层灰底会把深色窗口切开，看着不像一个整体。
 */
export const frame = {
  wrap: "margin:1.5em 0;border-radius:12px;overflow:hidden;background:#282c34;",
  // 标题栏不留底色，只靠内边距把圆点托起来
  bar: "padding:16px 20px 0;font-size:0;line-height:0;",
  dot: (color: string) =>
    `display:inline-block;width:11px;height:11px;border-radius:50%;margin-right:7px;vertical-align:middle;background:${color};`,
  // 取自图片：红黄绿三色的实测值
  dots: ["#ff5f57", "#febc2e", "#28c840"],
  // 横向滚动：white-space:pre 不折行，overflow-x:auto 出滚动条。
  // font-family 必须显式给：微信不继承等宽字体，不写就会变正文字体，代码对不齐。
  // shortcut: 用户得知道能横向滑；短屏上长行会被截在视口外，需要时再加折行开关
  pre: "margin:0;padding:8px 20px 20px;font-family:Menlo,Consolas,'Courier New',monospace;font-size:14px;line-height:1.7;overflow-x:auto;white-space:pre;",
} as const;