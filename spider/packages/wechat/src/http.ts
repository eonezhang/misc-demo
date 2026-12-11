import { ErrorKind, WechatError, kindOfErrcode } from "@/errors";

/** 微信接口的 JSON 响应；字段随端点而变，用 mapping 里的函数收窄。 */
export type WechatJson = Record<string, any>;

export interface HttpOptions {
  base: string;
  timeoutMs: number;
  fetch: typeof fetch;
}

/**
 * 只负责把请求发出去，并把传输层失败翻译成 WechatError。
 * 不碰 token 存储：token 由调用方传进来，凭证失效怎么处理也由调用方决定。
 */
export interface Http {
  postJson(path: string, payload: unknown, token?: string): Promise<WechatJson>;
  postForm(
    path: string,
    image: Uint8Array<ArrayBuffer>,
    contentType: string,
    token: string,
  ): Promise<WechatJson>;
  /** 下载二进制（图片），不解析 errcode。 */
  getBytes(url: string): Promise<Uint8Array<ArrayBuffer>>;
}

export const createHttp = (options: HttpOptions): Http => {
  const base = options.base.replace(/\/+$/, "");

  const send = async (target: string, init: RequestInit): Promise<Response> => {
    try {
      return await options.fetch(target, { ...init, signal: AbortSignal.timeout(options.timeoutMs) });
    } catch (failure) {
      const timedOut = failure instanceof Error && failure.name === "TimeoutError";
      throw new WechatError(timedOut ? ErrorKind.TIMEOUT : ErrorKind.UNAVAILABLE);
    }
  };

  const withToken = (path: string, token?: string): string => {
    const url = `${base}${path}`;
    if (!token) return url;
    return `${url}${path.includes("?") ? "&" : "?"}access_token=${encodeURIComponent(token)}`;
  };

  const unwrap = async (response: Response): Promise<WechatJson> => {
    if (!response.ok) {
      throw new WechatError(ErrorKind.UNAVAILABLE, `公众号接口返回 HTTP ${response.status}`);
    }
    let body: WechatJson;
    try {
      body = (await response.json()) as WechatJson;
    } catch {
      throw new WechatError(ErrorKind.UNAVAILABLE, "公众号接口返回了无法解析的响应");
    }
    const errcode = Number(body.errcode ?? 0);
    if (errcode !== 0) throw new WechatError(kindOfErrcode(errcode), undefined, errcode);
    return body;
  };

  return {
    async postJson(path, payload, token) {
      const response = await send(withToken(path, token), {
        method: "POST",
        headers: { "Content-Type": "application/json; charset=utf-8" },
        body: JSON.stringify(payload),
      });
      return unwrap(response);
    },

    async postForm(path, image, contentType, token) {
      const form = new FormData();
      form.set("media", new Blob([image], { type: contentType }), `image.${extensionOf(contentType)}`);
      return unwrap(await send(withToken(path, token), { method: "POST", body: form }));
    },

    async getBytes(url) {
      const response = await send(url, { method: "GET" });
      if (!response.ok) {
        throw new WechatError(ErrorKind.UNAVAILABLE, `图片下载失败：HTTP ${response.status}`);
      }
      return new Uint8Array(await response.arrayBuffer());
    },
  };
};

const extensionOf = (contentType: string): string => {
  switch (contentType) {
    case "image/png":
      return "png";
    case "image/gif":
      return "gif";
    case "image/webp":
      return "webp";
    default:
      return "jpg";
  }
};