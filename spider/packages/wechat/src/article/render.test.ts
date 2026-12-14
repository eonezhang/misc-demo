import { describe, expect, it } from "vitest";

import { markdownToWechatHtml } from "@/article/render";

const render = (md: string, options?: Parameters<typeof markdownToWechatHtml>[1]) =>
  markdownToWechatHtml(md, options);

describe("markdownToWechatHtml", () => {
  // 微信会把 <style> 整个删掉，出现就说明主题没生效
  it("never emits a style tag", async () => {
    const html = await render("# T\n\n## A\n\n正文\n\n```ts\nconst a = 1;\n```");
    expect(html).not.toMatch(/<style/i);
  });

  // shiki 的小写 class / tabindex 在微信里没有样式表可用，只是噪音
  it("strips the class and tabindex shiki leaves behind", async () => {
    const html = await render("```ts\nconst a = 1;\n```");
    expect(html).not.toMatch(/class=/);
    expect(html).not.toMatch(/tabindex/);
  });

  it("wraps each code block in a mac window with three dots", async () => {
    const html = await render("```ts\nconst a = 1;\n```");
    // 圆点用真实字符画：微信会删掉带零宽字符的空装饰 span
    expect(html.match(/●/g)).toHaveLength(3);
    expect(html).toContain("#ff5f57");
    expect(html).toContain("#febc2e");
    expect(html).toContain("#28c840");
    // 窗口结构：section 包住标题栏和 pre，避免后台重写 div
    expect(html).toMatch(/<section style="[^"]*border-radius:12px[^"]*"><section/);
  });

  // 发光加在窗口外层：内层 pre 已有 overflow-x，阴影放那里会被裁掉
  it("puts a glow on the outer code window", async () => {
    const html = await render("```ts\nconst a = 1;\n```");
    const wrap = /<section style="([^"]*)"/.exec(html)?.[1] ?? "";
    expect(wrap).toContain("box-shadow:");
    expect(wrap).toContain("rgba(86,182,194,0.35)");
    expect(wrap.match(/box-shadow/g)).toHaveLength(1);
  });

  // 深色主题：底色和默认文字色都由 shiki 写在 pre 上，拼接时不能丢掉
  it("keeps the dark one-dark-pro background", async () => {
    const html = await render("```ts\nconst a = 1;\n```");
    expect(html).toContain("background-color:#282c34");
    expect(html).toContain("color:#abb2bf");
  });

  // 代码块之间不能有换行文本节点：裸换行会变成匿名行盒子，把行距翻倍
  it("puts no newline text between code lines", async () => {
    const html = await render("```ts\nconst a = 1;\n\nconst b = 2;\n```");
    const pre = /<pre[\s\S]*?<\/pre>/.exec(html)?.[0] ?? "";
    expect(pre).not.toMatch(/<\/code>\s+<code/);
    expect(pre).toContain("</code><code");
  });

  // 代码行靠行级 code 的 display:block 排版，不依赖 pre 的 white-space
  it("lays each code line out as a block and scrolls horizontally", async () => {
    const html = await render("```ts\nconst a = 1;\n```");
    expect(html).toMatch(/<pre style="[^"]*overflow-x:auto[^"]*">/);
    expect(html).toContain('<code style="display:block;"><span leaf="">');
    expect(html).not.toContain("pre-wrap");
  });

  // shiki 的 token 颜色是内联 style，这是整个方案能成立的原因
  it("keeps the inline token colours", async () => {
    const html = await render("```ts\nconst a = 1;\n```");
    expect(html).toMatch(/<span style="color:#[0-9A-Fa-f]{6}">/);
  });

  it("gives body elements inline styles", async () => {
    const html = await render("## 小标题\n\n段落。\n\n> 引用");
    expect(html).toContain('style="padding:14px 16px;'); // h2
    expect(html).toContain("line-height:1.75"); // p
    expect(html).toContain("border-left:3px solid"); // blockquote
  });

  // 五级标题逐级降调：h1 深块居中，h2/h3 靠左边线，h4 品牌色字，h5 灰字
  it("gives each heading level its own look", async () => {
    const html = await render("# 一\n\n## 二\n\n### 三\n\n#### 四\n\n##### 五");
    const styleOf = (level: string): string =>
      new RegExp(`<${level} style="([^"]*)"`).exec(html)?.[1] ?? "";

    expect(styleOf("h1")).toContain("text-align:center");
    expect(styleOf("h1")).toContain("background:#1f2937");
    expect(styleOf("h2")).toContain("border-left:4px solid #0969da");
    expect(styleOf("h2")).toContain("background:#f0f6ff");
    expect(styleOf("h3")).toContain("border-left:3px solid #0969da");
    expect(styleOf("h4")).toContain("color:#0969da");
    expect(styleOf("h5")).toContain("color:#57606a");
    // 装饰只能落在自身属性上，伪元素会被微信删掉
    expect(html).not.toContain("::before");
    // 平台限字号 20px；标题间距全由 padding 撑，不靠 margin
    for (const level of ["h1", "h2", "h3", "h4", "h5"]) {
      const style = styleOf(level);
      expect(style, level).not.toContain("margin");
      expect(Number(/font-size:(\d+)px/.exec(style)?.[1]), level).toBeLessThanOrEqual(20);
    }
  });

  // 手机屏幕上只有 max-width:100% 有意义，srcset / picture 都会被微信删掉
  it("makes images responsive", async () => {
    const html = await render("![图](assets/a.png)");
    expect(html).toContain("max-width:100%");
    expect(html).toContain("height:auto");
  });

  it("styles inline code but not code inside a block", async () => {
    const html = await render("正文 `inline` 代码\n\n```ts\nconst a = 1;\n```");
    // 行内代码有底色
    expect(html).toContain('<code style="padding:2px 6px;background:#f6f8fa');
    // 代码块里的 code 只负责逐行布局，套行内样式会盖掉代码块的底色
    const block = /<pre[\s\S]*?<\/pre>/.exec(html)?.[0] ?? "";
    expect(block).toContain('<code style="display:block;">');
  });

  it("asks resolveImage to swap every image source", async () => {
    const seen: string[] = [];
    const html = await render("![a](x.png)\n\n![b](y.png)", {
      resolveImage: async (src) => {
        seen.push(src);
        return `https://mmecoa.qpic.cn/${src}`;
      },
    });
    expect(seen).toEqual(["x.png", "y.png"]);
    expect(html).toContain("https://mmecoa.qpic.cn/x.png");
  });

  // 一张图传不上去就整篇不发：半截失效链接比不发更糟
  it("fails loudly when an image cannot be resolved", async () => {
    await expect(
      render("![a](x.png)", {
        resolveImage: async () => {
          throw new Error("upload failed");
        },
      }),
    ).rejects.toThrow(/图片处理失败/);
  });

  // 正文自带 h1 与 Draft.title 相同时会显示两遍标题
  it("drops the leading h1 when it repeats the title", async () => {
    const html = await render("# 同名\n\n正文", { title: "同名" });
    expect(html).not.toContain("<h1");
    expect(html).toContain("正文");
  });

  it("keeps a leading h1 that differs from the title", async () => {
    const html = await render("# 别的标题\n\n正文", { title: "真标题" });
    expect(html).toContain("<h1");
  });

  it("supports gfm tables", async () => {
    const html = await render("| 列 | 值 |\n|---|---:|\n| a | 1 |");
    expect(html).toContain("<table");
    expect(html).toContain("border-collapse:collapse");
    expect(html).toContain("text-align:right");
  });

  it("keeps loose-list paragraphs as blocks", async () => {
    const html = await render("1. 第一项\n\n   第一项第二段\n\n2. 第二项");
    expect(html).not.toContain("<section><p");
    expect(html.match(/<li[ >]/g)).toHaveLength(2);
    expect(html.match(/<p[ >]/g)).toHaveLength(3);
  });

  it("adapts text, lists and code for the editor without losing content", async () => {
    const markdown = [
      "# 一级标题",
      "",
      "## 二级标题",
      "",
      "正文 **粗体** 与 `inline`。",
      "",
      "1. 第一项 `PORT=3022`",
      "2. 第二项",
      "   - 子项",
      "",
      "```ts",
      "const a = 1;",
      "",
      "const b = 2;",
      "```",
    ].join("\n");
    const html = await render(markdown);

    expect(html).toContain('<h1 style="padding:20px 24px;background:#1f2937;');
    expect(html).toContain("<strong style=\"font-weight:600;color:#1a1a1a;\"><span leaf=\"\"");
    expect(html).toContain('<code style="padding:2px 6px;background:#f6f8fa');
    expect(html).toContain("<ol");
    expect(html).toContain("<ul");
    expect(html).not.toMatch(/<li[^>]*>(?!\s*<section)/);
    expect(html).toContain("PORT=3022");

    const block = /<pre[\s\S]*?<\/pre>/.exec(html)?.[0] ?? "";
    const codeLines = block.match(/<code style="display:block;">[\s\S]*?<\/code>/g) ?? [];
    expect(codeLines).toHaveLength(3);
    expect(codeLines[0]).toContain("const");
    expect(codeLines[1]).toBe('<code style="display:block;"><span leaf="">&nbsp;</span></code>');
    expect(codeLines[2]).toContain("const");
    expect(html.match(/●/g)).toHaveLength(3);
    expect(html).toContain('</code><code style="display:block;">');
  });

  it("uses paragraph margins for body spacing but preserves code blank lines", async () => {
    const html = await render("第一段\n\n\n\n第二段\n\n```txt\na\n\nb\n```");
    expect(html.match(/<p[ >]/g)).toHaveLength(2);
    expect(html).not.toMatch(/<p[^>]*>\s*(?:<span[^>]*>\s*<br|<br)/);
    expect(html.match(/<code style="display:block;"><span leaf="">/g)).toHaveLength(3);
    expect(html).toContain('<code style="display:block;"><span leaf="">&nbsp;</span></code>');
  });

  it("replaces ordinary spaces inside each code line with nbsp", async () => {
    const html = await render("```ts\n  const message = 'hello world';\n```");
    const block = /<pre[\s\S]*?<\/pre>/.exec(html)?.[0] ?? "";
    expect(block).toContain('<code style="display:block;"><span leaf="">');
    expect(block).toContain("&nbsp;&nbsp;");
    expect(block).toContain("&nbsp;message");
    expect(block).not.toMatch(/<span style="color:[^"]+">[^<]* [^<]*<\/span>/);
  });

  it("renders the remaining inline and block elements as a clean fragment", async () => {
    const html = await render(
      "#### 四级\n\n##### 五级\n\n###### 六级\n\n> 引用\n\n[链接](https://example.com)\n\n| 列 | 值 |\n|---|---|\n| a | 1 |\n\n![图](assets/a.png)",
    );
    expect(html).toContain("<h4");
    expect(html).toContain("<h5");
    expect(html).toContain("<h6");
    expect(html).toContain("<blockquote");
    expect(html).toContain('<a href="https://example.com" style="color:#0969da;text-decoration:none;"');
    expect(html).toContain("<table");
    expect(html).toContain("<img");
    expect(html).not.toMatch(/<(?:style|script|html|head|body)\b|\s(?:class|id|tabindex|on\w+)=/i);
    expect(html).not.toContain("<div");
  });

  it("keeps raw html as text rather than injecting it into the article", async () => {
    const html = await render('<img src=x onerror="alert(1)">');
    expect(html).toContain("&#x3C;img src=x onerror=\"alert(1)\">");
    expect(html).not.toContain("<img src=x");
  });
});