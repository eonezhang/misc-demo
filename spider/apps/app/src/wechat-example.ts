import { Redis } from "ioredis";
import { ErrorKind, RemoteSource, WechatClient, WechatError, createRedisTokenStore } from "@spider/wechat";

const appId = process.env.WECHAT_APP_ID;
const appSecret = process.env.WECHAT_APP_SECRET;
if (!appId || !appSecret) throw new Error("WECHAT_APP_ID / WECHAT_APP_SECRET 未设置（见 .env.example）");

// 配了 REDIS_URL 就走共享缓存：多节点只有一个会去刷 token；不配就用进程内缓存（单机）
const redis = process.env.REDIS_URL ? new Redis(process.env.REDIS_URL) : null;
const tokenStore = redis ? createRedisTokenStore(redis) : undefined;

// 一个客户端对应一个公众号账号；token 在实例内缓存，别每次请求都 new
const wechat = new WechatClient({ appId, appSecret, tokenStore });

const page = await wechat.listRemote(RemoteSource.DRAFT, 0, 5);
console.log(`草稿共 ${page.total} 篇，本页 ${page.items.length} 篇`);
for (const item of page.items) {
  console.log(`- [${item.sourceId}] ${item.title} · ${item.updatedAt?.toISOString() ?? "未知时间"}`);
}

// 详情里的 html 是微信原始正文，转成自己的格式再落库
const [first] = page.items;
if (first) {
  const article = await wechat.getRemoteArticle(RemoteSource.DRAFT, first.sourceId);
  console.log(`正文长度 ${article.html.length}，封面 ${article.coverUrl || "(无)"}`);
}

// errcode 都被翻译成 WechatError；只有 TIMEOUT / UNAVAILABLE 值得重试
try {
  await wechat.deleteDraft("not-a-real-media-id");
} catch (error) {
  if (!(error instanceof WechatError)) throw error;
  const retryable = error.kind === ErrorKind.TIMEOUT || error.kind === ErrorKind.UNAVAILABLE;
  console.warn(`删除失败 kind=${error.kind} errcode=${error.errcode ?? "-"} 可重试=${retryable}`);
}

// ioredis 默认自动重连，不主动断开会挂着进程
await redis?.quit();