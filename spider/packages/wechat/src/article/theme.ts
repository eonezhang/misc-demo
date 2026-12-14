/**
 * 微信正文能接受的样式：只有内联 `style`。`<style>` 标签会被平台整个删掉，
 * `class` 会保留但没有样式表可查，所以这里每一组都是「标签 → style 字符串」。
 *
 * 配色取自 GitHub Light，和 shiki 的 `github-light` 主题同一套色，代码块的
 * 底色和 token 颜色才接得上。
 */

/** 普通正文元素。 */
export const theme = {
  // 五级标题靠「块 → 色块 → 竖线 → 彩色字 → 灰字」递降，不用伪元素：微信会把
  // ::before 和 <style> 一起删掉，装饰只能落在元素自身的边框和底色上。
  // 不用 margin：间距全由 padding 撑开，字号不超平台上限 20px。
  h1: "padding:8px;background:#0969da;border-radius:8px 8px 0 0;text-align:center;font-size:18px;font-weight:600;line-height:1.3;letter-spacing:1px;",
  h2: "padding:14px;background:#f0f6ff;border-left:4px solid #0969da;border-radius:0 8px 8px 0;font-size:16px;font-weight:600;line-height:1.45;color:#0d1b2a;",
  h3: "padding:14px;border-left:3px solid #0969da;font-size:16px;font-weight:600;line-height:1.45;color:#1a1a1a;",
  h4: "padding:12px;font-size:16px;font-weight:600;line-height:1.45;color:#0969da;",
  h5: "padding:10px;font-size:15px;font-weight:600;line-height:1.45;color:#57606a;",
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
  // 发光用两层 box-shadow：近处青色、远处紫色，都取自 one-dark-pro 的 token 色，
  // 和代码高亮同一套光。overflow:hidden 只裁子节点，不会裁掉自己的阴影。
  wrap: "margin:1.5em 0;border-radius:12px;overflow:hidden;background:#282c34;box-shadow:0 0 20px rgba(86,182,194,0.35),0 0 44px rgba(198,120,221,0.22);",
  // 圆点靠真实字符画出来：微信会清掉零宽字符，空的装饰 span 随之被整个删掉，
  // 而带文字和颜色的小节点能存活（和代码高亮同一个道理）。
  bar: "padding:16px 20px 0;line-height:1;",
  dot: (color: string) => `font-size:12px;line-height:1;color:${color};margin-right:7px;`,
  // 取自图片：红黄绿三色的实测值
  dots: ["#ff5f57", "#febc2e", "#28c840"],
  // 长行横向滚动，不撑开正文宽度。不给 white-space:pre 和 font-family：
  // 微信会重写这两个属性，代码由行级 code 的 display:block 排版。
  pre: "margin:0;padding:8px 20px 20px;font-size:14px;line-height:1.7;overflow-x:auto;",
} as const;
