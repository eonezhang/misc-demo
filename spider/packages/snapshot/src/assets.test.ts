import { describe, expect, it } from "vitest";

import { rewriteImageSources } from "@/assets";

describe("rewriteImageSources", () => {
  it("points images at the local assets dir and lists them", () => {
    const { html, assets } = rewriteImageSources(
      `<p><img src="https://cdn.example.com/a.png"></p>`,
      "https://example.com/post",
    );

    expect(html).not.toContain("https://cdn.example.com");
    expect(html).toContain("assets/");
    expect(assets).toHaveLength(1);
    expect(assets[0]?.url).toBe("https://cdn.example.com/a.png");
    expect(assets[0]?.localPath).toMatch(/^assets\/[0-9a-f]{12}\.png$/);
  });

  it("resolves relative urls against the page url", () => {
    const { assets } = rewriteImageSources(`<img src="/img/b.jpg">`, "https://example.com/a/c.html");
    expect(assets[0]?.url).toBe("https://example.com/img/b.jpg");
  });

  it("prefers data-src so lazy-loaded pages get the real image", () => {
    const { html, assets } = rewriteImageSources(
      `<img src="placeholder.gif" data-src="/real.png">`,
      "https://example.com/",
    );
    expect(assets[0]?.url).toBe("https://example.com/real.png");
    expect(html).toContain('data-src=""');
    expect(html).not.toContain("placeholder.gif");
  });

  it("downloads a repeated image only once", () => {
    const { assets } = rewriteImageSources(
      `<img src="/a.png"><img src="/a.png">`,
      "https://example.com/",
    );
    expect(assets).toHaveLength(1);
  });

  it("leaves data uris and non-image tags alone", () => {
    const input = `<img src="data:image/png;base64,AAA"><p>text</p>`;
    const { html, assets } = rewriteImageSources(input, "https://example.com/");
    expect(html).toBe(input);
    expect(assets).toHaveLength(0);
  });

  it("keeps the extension from the url path, ignoring the query string", () => {
    const { assets } = rewriteImageSources(
      `<img src="/pic.webp?v=3">`,
      "https://example.com/",
    );
    expect(assets[0]?.localPath).toMatch(/\.webp$/);
  });

  it("honours a custom asset dir", () => {
    const { html, assets } = rewriteImageSources(`<img src="/a.png">`, "https://e.com/", "img");
    expect(html).toContain('src="img/');
    expect(assets[0]?.localPath).toMatch(/^img\//);
  });

  // 微信的懒加载：data-src 先为空串，真图只在进视口后写进 src。
  // 旧的 `?? ` 不会回退（空串不为 null），整个 img 就被跳过了。
  it("falls back to src when data-src is an empty string", () => {
    const { assets } = rewriteImageSources(
      `<img data-src="" src="https://mmecoa.qpic.cn/real.jpg">`,
      "https://example.com/",
    );
    expect(assets[0]?.url).toBe("https://mmecoa.qpic.cn/real.jpg");
  });

  // 1x1 透明 SVG 占位图没有内容，留着只会在 markdown 里变成几 KB 的 data URI
  it("drops svg placeholder images instead of carrying the data uri", () => {
    const svg = `data:image/svg+xml,%3Csvg width='1px' height='1px'%3E%3C/svg%3E`;
    const { html, assets } = rewriteImageSources(`<p>a</p><img src="${svg}"><p>b</p>`, "https://e.com/");
    expect(html).toBe("<p>a</p><p>b</p>");
    expect(assets).toHaveLength(0);
  });

  // src 的正则曾经先匹配上 data-src 里的同名片段，导致 src 没被改写
  it("rewrites src without touching the data-src attribute name", () => {
    const { html } = rewriteImageSources(
      `<img data-src="https://cdn.example.com/a.png" src="x">`,
      "https://example.com/",
    );
    expect(html).toMatch(/src="assets\/[0-9a-f]{12}\.png"/);
    expect(html).not.toContain("data-src=\"https://cdn.example.com");
  });

  // 微信图片地址没有后缀（/sz_mmecoa_png/xxx），扩展名只能从 data-type 来
  it("takes the extension from data-type when the url has none", () => {
    const { assets } = rewriteImageSources(
      `<img data-type="png" src="https://mmecoa.qpic.cn/sz_mmecoa_png/uCnoMia2oYCS">`,
      "https://example.com/",
    );
    expect(assets[0]?.localPath).toMatch(/\.png$/);
  });
});