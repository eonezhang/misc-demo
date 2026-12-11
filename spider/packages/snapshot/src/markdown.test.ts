import { describe, expect, it } from "vitest";

import { htmlToMarkdown, titleOf } from "@/markdown";

describe("htmlToMarkdown", () => {
  it("converts headings, emphasis and lists", () => {
    const md = htmlToMarkdown("<h2>Sub</h2><p>A <b>bold</b> word</p><ul><li>one</li><li>two</li></ul>");
    expect(md).toContain("## Sub");
    expect(md).toContain("**bold**");
    // turndown 会在标记后补对齐空格（- one 与 -   one 等价）
    expect(md).toMatch(/^- +one$/m);
    expect(md).toMatch(/^- +two$/m);
  });

  it("keeps image references as markdown images", () => {
    const md = htmlToMarkdown(`<img src="assets/abc.png" alt="cover">`);
    expect(md).toBe("![cover](assets/abc.png)");
  });

  it("uses fenced code blocks", () => {
    const md = htmlToMarkdown("<pre><code>const a = 1;\nconst b = 2;</code></pre>");
    expect(md).toContain("```");
    expect(md).toContain("const a = 1;");
  });

  it("prepends a heading when a title is given", () => {
    expect(htmlToMarkdown("<p>body</p>", { title: "Hello" })).toBe("# Hello\n\nbody");
  });

  it("omits the heading when no title is given", () => {
    expect(htmlToMarkdown("<p>body</p>")).toBe("body");
  });

  it("drops links with no text", () => {
    const md = htmlToMarkdown(`<p>a<a href="/x"><span>  </span></a>b</p>`);
    expect(md).not.toContain("/x");
  });

  // 公众号整页带几十个内联脚本，曾经把几 MB JS 源码当成正文写进 markdown
  it("never lets scripts and styles into the body", () => {
    const html = `<html><head><style>p{color:red}</style>
      <script>var biz = "x";</script></head>
      <body><p>正文</p><script>window.logs = {big: 1};</script>
      <style>.qr{}</style><noscript>请开启 JS</noscript><svg><path/></svg>
      <iframe src="x"></iframe></body></html>`;
    const md = htmlToMarkdown(html);
    expect(md).toBe("正文");
    expect(md).not.toContain("var biz");
    expect(md).not.toContain("window.logs");
  });

  // 微信编辑器把续行文字放进 section，按块级处理会把列表项拆成两段
  it("keeps a list item in one piece when it holds a section", () => {
    const html = `<ul><li><strong>甲</strong><section>：说明甲</section></li>
      <li><strong>乙</strong><section>：说明乙</section></li></ul>`;
    const md = htmlToMarkdown(html);
    expect(md).toMatch(/^- +\*\*甲\*\*：说明甲$/m);
    expect(md).toMatch(/^- +\*\*乙\*\*：说明乙$/m);
  });

  // 正文自带 h1 时，不要再插一遍 title
  it("does not repeat a title the body already starts with", () => {
    const html = `<html><head><title>Same</title></head><body><h1>Same</h1><p>body</p></body></html>`;
    const md = htmlToMarkdown(html, { title: "Same" });
    expect(md.match(/^# Same$/gm)).toHaveLength(1);
  });

  // base64 位图是真实内容，得留下
  it("keeps base64 image data uris", () => {
    const md = htmlToMarkdown(`<img src="data:image/png;base64,iVBORw0KGgo=" alt="x">`);
    expect(md).toContain("data:image/png;base64");
  });
});

describe("titleOf", () => {
  it("extracts and decodes the title", () => {
    expect(titleOf("<html><head><title>A &amp; B</title></head></html>")).toBe("A & B");
  });

  it("collapses whitespace", () => {
    expect(titleOf("<title>\n  spaced   out \n</title>")).toBe("spaced out");
  });

  it("decodes numeric entities", () => {
    expect(titleOf("<title>&#20013;&#x6587;</title>")).toBe("中文");
  });

  it("returns empty string without a title tag", () => {
    expect(titleOf("<html><body>x</body></html>")).toBe("");
  });
});