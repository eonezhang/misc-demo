/** 微信 errcode 的分类：鉴权/配额/内容属于确定性失败，UNAVAILABLE/TIMEOUT 可以重试。 */
export const ErrorKind = {
  AUTH: "AUTH",
  FREQUENCY: "FREQUENCY",
  CONTENT: "CONTENT",
  UNAVAILABLE: "UNAVAILABLE",
  TIMEOUT: "TIMEOUT",
} as const;
export type ErrorKind = (typeof ErrorKind)[keyof typeof ErrorKind];

/** 面向用户的安全文案；绝不包含 appSecret 或 access_token。 */
const MESSAGES: Record<ErrorKind, string> = {
  AUTH: "公众号凭证或服务器 IP 白名单配置有误",
  FREQUENCY: "公众号接口调用频率或发布配额已达上限",
  CONTENT: "公众号拒绝了本次内容，请检查标题、正文与素材",
  UNAVAILABLE: "公众号接口暂不可用",
  TIMEOUT: "公众号接口响应超时",
};

export class WechatError extends Error {
  readonly kind: ErrorKind;
  readonly errcode: number | undefined;

  constructor(kind: ErrorKind, message: string = MESSAGES[kind], errcode?: number) {
    super(message);
    this.name = "WechatError";
    this.kind = kind;
    this.errcode = errcode;
  }
}

const AUTH_CODES = new Set([40001, 40013, 40014, 40125, 40164, 42001, 48001]);
const FREQUENCY_CODES = new Set([45009, 45011]);

export const kindOfErrcode = (code: number): ErrorKind =>
  AUTH_CODES.has(code) ? ErrorKind.AUTH : FREQUENCY_CODES.has(code) ? ErrorKind.FREQUENCY : ErrorKind.CONTENT;