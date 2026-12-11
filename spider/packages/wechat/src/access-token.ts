import { ErrorKind, WechatError } from "@/errors";
import type { Http } from "@/http";
import { type TokenStore, memoryTokenStore } from "@/token-store";

export interface AccessTokenOptions {
  appId: string;
  appSecret: string;
  /** 只用来调 /stable_token，不需要 token 的请求。 */
  http: Http;
  /** token 存放处。集群里传 Redis 实现，不传则进程内缓存（单机）。 */
  store?: TokenStore;
}

export interface AccessToken {
  /** 取 token；forceRefresh 用于上游报凭证失效后强制换新。 */
  get(forceRefresh?: boolean): Promise<string>;
  /** 丢弃缓存，下次 get 会重新申请。 */
  invalidate(): Promise<void>;
}

/** token 提前 5 分钟失效，避免边界处拿着即将过期的 token 发请求。 */
const TOKEN_SAFETY_MS = 5 * 60_000;
/** 刷新锁的存活时间：够一次 /stable_token 调用，节点崩了也不会永久占锁。 */
const LOCK_TTL_MS = 10_000;
/** 抢不到锁时轮询等别人刷完：40 × 50ms = 2s，与 cms-server 的 RedisWechatTokenStore 一致。 */
const WAIT_ATTEMPTS = 40;
const WAIT_MILLIS = 50;

/**
 * 稳定版 token 的取用与刷新。集群里多节点共享 store 时，只有抢到锁的那个去调微信，
 * 其余节点等它写回，而不是一起打微信把频率配额打满。
 */
export const createAccessToken = (options: AccessTokenOptions): AccessToken => {
  const store = options.store ?? memoryTokenStore();

  const refresh = async (forceRefresh: boolean): Promise<string> => {
    const body = await options.http.postJson("/cgi-bin/stable_token", {
      grant_type: "client_credential",
      appid: options.appId,
      secret: options.appSecret,
      force_refresh: forceRefresh,
    });
    const value = body.access_token;
    if (typeof value !== "string" || !value) {
      throw new WechatError(ErrorKind.AUTH, "微信未返回 access_token");
    }
    // 提前 5 分钟过期，靠 store 的 ttl 保证临期不会拿旧 token
    const ttl = Number(body.expires_in ?? 7200) * 1000 - TOKEN_SAFETY_MS;
    await store.write(value, Math.max(60_000, ttl));
    return value;
  };

  return {
    async invalidate() {
      await store.clear();
    },

    async get(forceRefresh = false) {
      if (forceRefresh) {
        await store.clear();
      } else {
        const cached = await store.read();
        if (cached) return cached;
      }

      const release = await store.tryLock(LOCK_TTL_MS);
      if (release) {
        try {
          // 抢到锁后再看一次：上一个持锁节点可能刚写完
          const cached = await store.read();
          return cached ?? (await refresh(forceRefresh));
        } finally {
          await release();
        }
      }

      // 没抢到锁：等持锁节点写回，而不是一起打微信
      for (let attempt = 0; attempt < WAIT_ATTEMPTS; attempt++) {
        await sleep(WAIT_MILLIS);
        const cached = await store.read();
        if (cached) return cached;
      }
      // 持锁节点挂了或超时：自己再抢一次，抢不到也得拿到 token
      // shortcut: 等满 2s 仍抢不到锁就直接刷（stable_token 不带 force_refresh 时幂等，只是偶尔多一次调用）；要严格单人刷就调大 WAIT_ATTEMPTS
      const retry = await store.tryLock(LOCK_TTL_MS);
      try {
        return (await store.read()) ?? (await refresh(forceRefresh));
      } finally {
        await retry?.();
      }
    },
  };
};

const sleep = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));