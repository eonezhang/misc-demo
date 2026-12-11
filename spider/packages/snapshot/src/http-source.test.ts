import http from "node:http";
import type { AddressInfo } from "node:net";
import { mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import path from "node:path";
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from "vitest";

import { httpSource } from "@/http-source";
import { snapshotPage } from "@/snapshot";

const PNG = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
  "base64",
);

let server: http.Server;
let base: string;
let dir: string;

beforeAll(async () => {
  // 真起一个服务：fetch、重定向、404 这些只有走真网络才测得到
  server = http.createServer((req, res) => {
    if (req.url === "/post") {
      res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
      return res.end(
        `<html><head><title>文章</title></head><body>
           <p>正文</p><img src="/img/ok.png" alt="好图"><img src="/img/gone.png" alt="坏图">
         </body></html>`,
      );
    }
    if (req.url === "/old") {
      res.writeHead(302, { Location: "/post" });
      return res.end();
    }
    if (req.url === "/img/ok.png") {
      res.writeHead(200, { "Content-Type": "image/png" });
      return res.end(PNG);
    }
    res.writeHead(404);
    res.end("not found");
  });
  await new Promise<void>((done) => server.listen(0, "127.0.0.1", done));
  base = `http://127.0.0.1:${(server.address() as AddressInfo).port}`;
});

afterAll(async () => {
  await new Promise((done) => server.close(done));
});

beforeEach(async () => {
  dir = await mkdtemp(path.join(tmpdir(), "snapshot-http-"));
});
afterEach(async () => {
  await rm(dir, { recursive: true, force: true });
});

describe("httpSource", () => {
  it("reads the page and keeps the redirect target as the base url", async () => {
    const page = await httpSource().capture(`${base}/old`);
    expect(page.url).toBe(`${base}/post`);
    expect(page.html).toContain("正文");
  });

  it("reports a non-2xx as a fetch error", async () => {
    await expect(httpSource().capture(`${base}/missing`)).rejects.toMatchObject({ kind: "FETCH" });
  });

  it("downloads image bytes", async () => {
    const bytes = await httpSource().fetchBytes(`${base}/img/ok.png`);
    expect(bytes.byteLength).toBe(PNG.byteLength);
  });
});

describe("snapshotPage over real http", () => {
  it("writes html, markdown and only the images that exist", async () => {
    const source = httpSource();
    const result = await snapshotPage({ url: `${base}/post`, source, assets: source, target: { dir } });

    expect(result.savedAssets).toHaveLength(1);
    expect(result.failedAssets).toEqual([{ url: `${base}/img/gone.png`, reason: "图片下载失败：HTTP 404" }]);

    const markdown = await readFile(result.markdownPath, "utf8");
    expect(markdown).toContain("![好图](assets/");
    // 坏图不留死链
    expect(markdown).not.toContain("坏图");

    // HTML 存档里的图片地址也已改成本地，单独打开能看到图
    const html = await readFile(result.htmlPath!, "utf8");
    expect(html).toContain('src="assets/');
    expect(html).not.toContain(`${base}/img/ok.png`);
  });
});