import { ErrorKind, WechatError } from "@/errors";
import { type AccessToken, createAccessToken } from "@/access-token";
import { type Http, type WechatJson, createHttp } from "@/http";
import {
  arrayOf,
  articleBody,
  asText,
  firstNews,
  toArticle,
  toPublication,
  toSummary,
} from "@/mapping";
import type { TokenStore } from "@/token-store";
import {
  RemoteSource,
  type Draft,
  type PublicationResult,
  type RemoteArticle,
  type RemoteArticleSummary,
  type RemotePage,
} from "@/types";

export interface WechatClientOptions {
  appId: string;
  appSecret: string;
  apiBaseUrl?: string;
  timeoutMs?: number;
  /** 默认用 Node 内置 fetch；测试里可以替换。 */
  fetch?: typeof fetch;
  /** token 存放处。集群里传 Redis 实现，不传则进程内缓存（单机）。 */
  tokenStore?: TokenStore;
}

const DEFAULT_BASE_URL = "https://api.weixin.qq.com";
const DEFAULT_TIMEOUT_MS = 10_000;

/**
 * 公众号官方 API 的客户端，只管端点：哪个路径、什么载荷、返回怎么映射。
 * 传输细节在 http.ts，token 生命周期在 access-token.ts，字段映射在 mapping.ts。
 * 一个实例对应一个公众号账号。
 */
export class WechatClient {
  readonly #http: Http;
  readonly #token: AccessToken;

  constructor(options: WechatClientOptions) {
    if (!options.appId || !options.appSecret) {
      throw new WechatError(ErrorKind.AUTH, "wechat appId and appSecret are required");
    }
    this.#http = createHttp({
      base: options.apiBaseUrl ?? DEFAULT_BASE_URL,
      timeoutMs: options.timeoutMs ?? DEFAULT_TIMEOUT_MS,
      fetch: options.fetch ?? fetch,
    });
    this.#token = createAccessToken({
      appId: options.appId,
      appSecret: options.appSecret,
      http: this.#http,
      store: options.tokenStore,
    });
  }

  /** 取 access token。提前 5 分钟失效，集群里多节点共享 store 时只有一个节点去刷。 */
  async accessToken(forceRefresh = false): Promise<string> {
    return this.#token.get(forceRefresh);
  }

  /** 正文内图片上传，返回可直接写进 html 的微信图床地址。 */
  async uploadContentImage(image: Uint8Array<ArrayBuffer>, contentType = "image/jpeg"): Promise<string> {
    const body = await this.#withToken((token) =>
      this.#http.postForm("/cgi-bin/media/uploadimg", image, contentType, token),
    );
    const url = asText(body.url);
    if (!url) throw new WechatError(ErrorKind.CONTENT, "微信未返回图片地址");
    return url;
  }

  /** 封面永久素材，返回 thumb_media_id。 */
  async uploadCoverMaterial(image: Uint8Array<ArrayBuffer>, contentType = "image/jpeg"): Promise<string> {
    const body = await this.#withToken((token) =>
      this.#http.postForm("/cgi-bin/material/add_material?type=image", image, contentType, token),
    );
    const mediaId = asText(body.media_id);
    if (!mediaId) throw new WechatError(ErrorKind.CONTENT, "微信未返回封面素材 ID");
    return mediaId;
  }

  async createDraft(draft: Draft): Promise<string> {
    const body = await this.#post("/cgi-bin/draft/add", { articles: [articleBody(draft)] });
    const mediaId = asText(body.media_id);
    if (!mediaId) throw new WechatError(ErrorKind.CONTENT, "微信未返回草稿 ID");
    return mediaId;
  }

  async updateDraft(mediaId: string, draft: Draft): Promise<void> {
    await this.#post("/cgi-bin/draft/update", { media_id: mediaId, index: 0, articles: articleBody(draft) });
  }

  /** 草稿列表里的 update_time；扫描到上限仍找不到时返回 null（草稿可能已删除）。 */
  async draftUpdatedAt(mediaId: string): Promise<Date | null> {
    for await (const page of this.#scan(RemoteSource.DRAFT, 20, 500)) {
      for (const item of page.items) {
        if (item.sourceId === mediaId) return item.updatedAt;
      }
    }
    return null;
  }

  async deleteDraft(mediaId: string): Promise<void> {
    await this.#post("/cgi-bin/draft/delete", { media_id: mediaId });
  }

  async submitPublication(mediaId: string): Promise<string> {
    const body = await this.#post("/cgi-bin/freepublish/submit", { media_id: mediaId });
    const publishId = asText(body.publish_id);
    if (!publishId) throw new WechatError(ErrorKind.UNAVAILABLE, "微信未返回发布任务 ID");
    return publishId;
  }

  async publicationStatus(publishId: string): Promise<PublicationResult> {
    return toPublication(publishId, await this.#post("/cgi-bin/freepublish/get", { publish_id: publishId }));
  }

  async listRemote(source: RemoteSource, offset = 0, count = 20): Promise<RemotePage> {
    const body = await this.#batchGet(source, offset, count, true);
    const items: RemoteArticleSummary[] = [];
    for (const item of arrayOf(body.item)) {
      items.push(toSummary(source, item));
    }
    return { items, total: Number(body.total_count ?? 0), offset, count };
  }

  /** PUBLISHED 来源没有按 article_id 取单篇的接口，只能翻列表；设硬上限防止无界调用。 */
  async getRemoteArticle(source: RemoteSource, sourceId: string): Promise<RemoteArticle> {
    if (source === RemoteSource.DRAFT) {
      const body = await this.#post("/cgi-bin/draft/get", { media_id: sourceId });
      return toArticle(source, sourceId, firstNews(body.news_item), null);
    }
    for await (const page of this.#scan(source, 20, 500, false)) {
      for (const raw of page.raw) {
        if (asText(raw.article_id) === sourceId) {
          return toArticle(source, sourceId, firstNews(raw.content?.news_item), asText(raw.url) || null);
        }
      }
    }
    throw new WechatError(ErrorKind.CONTENT, "公众号里找不到这篇文章");
  }

  /** 下载微信图床图片；二进制响应不解析 errcode。 */
  async downloadImage(url: string): Promise<Uint8Array<ArrayBuffer>> {
    return this.#http.getBytes(url);
  }

  /** 逐页扫描，调用方在命中后 return 即可停止后续请求。 */
  async *#scan(
    source: RemoteSource,
    count: number,
    maxOffset: number,
    noContent = true,
  ): AsyncGenerator<{ items: RemoteArticleSummary[]; total: number; raw: WechatJson[] }> {
    for (let offset = 0; offset < maxOffset; offset += count) {
      const body = await this.#batchGet(source, offset, count, noContent);
      const raw = arrayOf(body.item);
      const items = raw.map((item) => toSummary(source, item));
      const total = Number(body.total_count ?? 0);
      yield { items, total, raw };
      if (offset + count >= total || raw.length === 0) return;
    }
  }

  async #batchGet(source: RemoteSource, offset: number, count: number, noContent: boolean) {
    const path = source === RemoteSource.DRAFT ? "/cgi-bin/draft/batchget" : "/cgi-bin/freepublish/batchget";
    return this.#post(path, { offset, count, no_content: noContent ? 1 : 0 });
  }

  /** 带上 token 发请求；凭证失效时清掉缓存，让下次调用重新申请。 */
  async #withToken<T>(run: (token: string) => Promise<T>): Promise<T> {
    try {
      return await run(await this.#token.get());
    } catch (error) {
      if (error instanceof WechatError && error.kind === ErrorKind.AUTH) await this.#token.invalidate();
      throw error;
    }
  }

  async #post(path: string, payload: unknown) {
    return this.#withToken((token) => this.#http.postJson(path, payload, token));
  }
}