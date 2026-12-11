import { describe, expect, it, vi } from "vitest";

import { ErrorKind, WechatError } from "@/errors";
import { createRedisTokenStore, memoryTokenStore } from "@/token-store";
import { PublishStatus, RemoteSource, publishStatusOf } from "@/types";
import { WechatClient } from "@/client";

type Handler = (url: string, init: RequestInit) => unknown;

/** 用假的 fetch 驱动客户端：按 URL 分发响应，并记录每次请求便于断言参数。 */
const stubFetch = (handler: Handler) => {
  const calls: { url: string; init: RequestInit }[] = [];
  const fn = (async (url: string | URL | Request, init: RequestInit = {}) => {
    const target = String(url);
    calls.push({ url: target, init });
    return new Response(JSON.stringify(handler(target, init)), {
      headers: { "Content-Type": "application/json" },
    });
  }) as typeof fetch;
  return { fn, calls };
};

const client = (handler: Handler) => {
  const stub = stubFetch(handler);
  const instance = new WechatClient({ appId: "app", appSecret: "secret", fetch: stub.fn });
  return { instance, calls: stub.calls };
};

describe("publishStatusOf", () => {
  it("maps known codes and falls back to FAILED", () => {
    expect(publishStatusOf(0)).toBe(PublishStatus.PUBLISHED);
    expect(publishStatusOf(1)).toBe(PublishStatus.PUBLISHING);
    expect(publishStatusOf(6)).toBe(PublishStatus.BANNED);
    expect(publishStatusOf(3)).toBe(PublishStatus.FAILED);
    expect(publishStatusOf(99)).toBe(PublishStatus.FAILED);
  });
});

describe("WechatClient", () => {
  it("requires credentials", () => {
    expect(() => new WechatClient({ appId: "", appSecret: "x" })).toThrow(WechatError);
  });

  it("caches the access token and reuses it", async () => {
    const { instance, calls } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok", expires_in: 7200 };
      return { total_count: 0, item: [] };
    });

    expect(await instance.accessToken()).toBe("tok");
    expect(await instance.accessToken()).toBe("tok");
    await instance.listRemote(RemoteSource.DRAFT);

    expect(calls.filter((call) => call.url.includes("/stable_token"))).toHaveLength(1);
    expect(calls.at(-1)?.url).toContain("access_token=tok");
  });

  it("refreshes the token when forced", async () => {
    let issued = 0;
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: `tok${++issued}`, expires_in: 7200 };
      return { total_count: 0, item: [] };
    });

    expect(await instance.accessToken()).toBe("tok1");
    expect(await instance.accessToken(true)).toBe("tok2");
  });

  it("translates errcode into a typed error and drops the token", async () => {
    let tokenCalls = 0;
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: `tok${++tokenCalls}`, expires_in: 7200 };
      return { errcode: 40001, errmsg: "invalid credential" };
    });

    await expect(
      instance.createDraft({ title: "t", html: "<p>x</p>", thumbMediaId: "m" }),
    ).rejects.toMatchObject({ kind: ErrorKind.AUTH, errcode: 40001 });

    await instance.accessToken(); // 缓存已清，应重新申请
    expect(tokenCalls).toBe(2);
  });

  it("does not leak credentials in the error message", async () => {
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      return { errcode: 40013 };
    });

    const error = await instance.deleteDraft("m").then(
      () => null,
      (failure: WechatError) => failure,
    );
    expect(error).toBeInstanceOf(WechatError);
    expect(error?.message).not.toContain("secret");
    expect(error?.message).not.toContain("tok");
  });

  it("keeps the token when the failure is about content", async () => {
    let tokenCalls = 0;
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: `tok${++tokenCalls}`, expires_in: 7200 };
      return { errcode: 45009 };
    });

    await expect(instance.deleteDraft("m")).rejects.toMatchObject({ kind: ErrorKind.FREQUENCY });
    await instance.accessToken();
    expect(tokenCalls).toBe(1);
  });

  it("lists a remote page with mapped summaries", async () => {
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      return {
        total_count: 1,
        item: [
          {
            media_id: "media-1",
            update_time: 1_700_000_000,
            content: {
              news_item: [{ title: "标题", author: "作者", digest: "摘要", thumb_url: "https://img/1.jpg" }],
            },
          },
        ],
      };
    });

    const page = await instance.listRemote(RemoteSource.DRAFT, 0, 20);
    expect(page.total).toBe(1);
    expect(page.items).toHaveLength(1);
    expect(page.items[0]).toMatchObject({
      source: RemoteSource.DRAFT,
      sourceId: "media-1",
      title: "标题",
      author: "作者",
      coverUrl: "https://img/1.jpg",
    });
    expect(page.items[0]?.updatedAt?.getTime()).toBe(1_700_000_000_000);
  });

  it("reads a draft article and falls back to the first image as cover", async () => {
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      return {
        news_item: [{ title: "t", content: '<p><img data-src="https://img/cover.png"></p>', update_time: 0 }],
      };
    });

    const article = await instance.getRemoteArticle(RemoteSource.DRAFT, "media-1");
    expect(article.coverUrl).toBe("https://img/cover.png");
    expect(article.updatedAt).toBeNull();
  });

  it("scans published pages to find one article by article_id", async () => {
    let batchCalls = 0;
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      batchCalls += 1;
      // 第一页没有目标文章，第二页才有；total=40 用满两页
      if (batchCalls === 1) {
        return { total_count: 40, item: [{ article_id: "other", content: { news_item: [{ title: "x" }] } }] };
      }
      return {
        total_count: 40,
        item: [{ article_id: "target", url: "https://mp/x", content: { news_item: [{ title: "目标" }] } }],
      };
    });

    const article = await instance.getRemoteArticle(RemoteSource.PUBLISHED, "target");
    expect(article).toMatchObject({ title: "目标", remoteUrl: "https://mp/x" });
    expect(batchCalls).toBe(2);
  });

  it("throws a content error when the article is missing", async () => {
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      return { total_count: 0, item: [] };
    });

    await expect(instance.getRemoteArticle(RemoteSource.PUBLISHED, "nope")).rejects.toMatchObject({
      kind: ErrorKind.CONTENT,
    });
  });

  it("stops scanning at the hard offset cap", async () => {
    let calls = 0;
    const { instance } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      calls += 1;
      // 谎报 total 很大，验证循环不会无限跑
      return { total_count: 100_000, item: [{ article_id: "a", content: { news_item: [{ title: "x" }] } }] };
    });

    await expect(instance.getRemoteArticle(RemoteSource.PUBLISHED, "missing")).rejects.toThrow();
    expect(calls).toBe(25); // 500 / 20 页后放弃
  });

  it("maps a timeout to ErrorKind.TIMEOUT", async () => {
    const instance = new WechatClient({
      appId: "app",
      appSecret: "secret",
      fetch: (async () => {
        throw Object.assign(new Error("timed out"), { name: "TimeoutError" });
      }) as typeof fetch,
    });

    await expect(instance.accessToken()).rejects.toMatchObject({ kind: ErrorKind.TIMEOUT });
  });

  it("maps a non-2xx response to UNAVAILABLE", async () => {
    const instance = new WechatClient({
      appId: "app",
      appSecret: "secret",
      fetch: (async () => new Response("oops", { status: 502 })) as typeof fetch,
    });

    await expect(instance.accessToken()).rejects.toMatchObject({ kind: ErrorKind.UNAVAILABLE });
  });

  it("uploads a content image as multipart and returns the url", async () => {
    const { instance, calls } = client((url) => {
      if (url.includes("/stable_token")) return { access_token: "tok" };
      return { url: "https://mmbiz/img.png" };
    });

    const url = await instance.uploadContentImage(new Uint8Array([1, 2, 3]), "image/png");
    expect(url).toBe("https://mmbiz/img.png");
    expect(calls.at(-1)?.init.body).toBeInstanceOf(FormData);
  });

  it("refreshes 5 minutes before the token expires", async () => {
    let issued = 0;
    const { instance } = client((url) => {
      // 7200s - 300s 安全期，剩下的寿命刚好 6900s
      if (url.includes("/stable_token")) return { access_token: `tok${++issued}`, expires_in: 7200 };
      return { total_count: 0, item: [] };
    });

    const start = Date.now();
    const clock = vi.spyOn(Date, "now").mockReturnValue(start);

    expect(await instance.accessToken()).toBe("tok1");

    // 未到 5 分钟安全期：直接复用
    clock.mockReturnValue(start + 6_800_000);
    expect(await instance.accessToken()).toBe("tok1");

    // 跨过安全期：重新申请
    clock.mockReturnValue(start + 7_000_000);
    expect(await instance.accessToken()).toBe("tok2");
    clock.mockRestore();
  });

  it("lets only one client refresh when many race for an expired token", async () => {
    // 共享同一个 store 模拟集群：锁在 store 上，不在进程内
    const store = memoryTokenStore();
    let tokenCalls = 0;
    let releaseRefresh: (() => void) | undefined;
    const gate = new Promise<void>((resolve) => {
      releaseRefresh = resolve;
    });

    const make = () =>
      new WechatClient({
        appId: "app",
        appSecret: "secret",
        tokenStore: store,
        fetch: (async (url: string | URL | Request) => {
          if (String(url).includes("/stable_token")) {
            tokenCalls += 1;
            await gate; // 卡住拿锁的那个，让其他节点都来得及等
            return new Response(JSON.stringify({ access_token: "tok", expires_in: 7200 }));
          }
          return new Response(JSON.stringify({ total_count: 0, item: [] }));
        }) as typeof fetch,
      });

    const clients = [make(), make(), make(), make(), make()];
    const pending = clients.map((client) => client.accessToken());
    // 等其余节点都进入等待状态，再放行唯一持锁者
    await new Promise((resolve) => setTimeout(resolve, 120));
    releaseRefresh?.();

    const tokens = await Promise.all(pending);
    expect(tokens).toEqual(["tok", "tok", "tok", "tok", "tok"]);
    expect(tokenCalls).toBe(1);
  });

  it("refreshes itself when the lock holder never writes back", async () => {
    const store = memoryTokenStore();
    // 别人持锁但永远不写 token，模拟持锁节点崩溃
    const stuck = await store.tryLock(10_000);
    let tokenCalls = 0;

    const racing = new WechatClient({
      appId: "app",
      appSecret: "secret",
      tokenStore: store,
      fetch: (async (url: string | URL | Request) => {
        if (String(url).includes("/stable_token")) {
          tokenCalls += 1;
          return new Response(JSON.stringify({ access_token: "tok", expires_in: 7200 }));
        }
        return new Response(JSON.stringify({ total_count: 0, item: [] }));
      }) as typeof fetch,
    });

    expect(await racing.accessToken()).toBe("tok");
    expect(tokenCalls).toBe(1);
    await stuck?.();
  });

  it("shares one token across clients through the same store", async () => {
    const store = memoryTokenStore();
    let tokenCalls = 0;
    const fetchStub = (async (url: string | URL | Request) => {
      if (String(url).includes("/stable_token")) {
        tokenCalls += 1;
        return new Response(JSON.stringify({ access_token: "shared", expires_in: 7200 }));
      }
      return new Response(JSON.stringify({ total_count: 0, item: [] }));
    }) as typeof fetch;

    const a = new WechatClient({ appId: "app", appSecret: "secret", tokenStore: store, fetch: fetchStub });
    const b = new WechatClient({ appId: "app", appSecret: "secret", tokenStore: store, fetch: fetchStub });

    expect(await a.accessToken()).toBe("shared");
    expect(await b.accessToken()).toBe("shared");
    expect(tokenCalls).toBe(1);
  });
});

describe("createRedisTokenStore", () => {
  /** 记录命令的假 Redis，够验证 SET NX PX 和 owner 校验的释放脚本。 */
  const fakeRedis = () => {
    const values = new Map<string, string>();
    const commands: string[] = [];
    return {
      values,
      commands,
      async get(key: string) {
        return values.get(key) ?? null;
      },
      async set(key: string, value: string, ...args: unknown[]) {
        commands.push(`set ${key} ${args.join(" ")}`);
        const nx = args.includes("NX");
        if (nx && values.has(key)) return null;
        values.set(key, value);
        return "OK";
      },
      async del(key: string) {
        values.delete(key);
        return 1;
      },
      async eval(script: string, _keys: number, key: string, owner: string) {
        commands.push(`eval ${key}`);
        if (!script.includes('redis.call("get"')) throw new Error("unexpected script");
        if (values.get(key) !== owner) return 0;
        values.delete(key);
        return 1;
      },
    };
  };

  it("writes with PX ttl and reads back", async () => {
    const redis = fakeRedis();
    const store = createRedisTokenStore(redis);
    await store.write("tok", 60_000);
    expect(await store.read()).toBe("tok");
    expect(redis.commands[0]).toBe("set spider:wechat:token: PX 60000");
  });

  it("grants the lock to one caller only", async () => {
    const store = createRedisTokenStore(fakeRedis());
    const first = await store.tryLock(10_000);
    expect(first).not.toBeNull();
    expect(await store.tryLock(10_000)).toBeNull();
    await first?.();
    expect(await store.tryLock(10_000)).not.toBeNull();
  });

  it("does not delete someone else's lock on release", async () => {
    const redis = fakeRedis();
    const store = createRedisTokenStore(redis);
    const release = await store.tryLock(10_000);
    // 模拟锁已过期后被别人抢到
    redis.values.set("spider:wechat:token:lock", "other-owner");
    await release?.();
    expect(redis.values.get("spider:wechat:token:lock")).toBe("other-owner");
  });

  it("honours a custom prefix to isolate environments", async () => {
    const redis = fakeRedis();
    const store = createRedisTokenStore(redis, { prefix: "dev:wx:" });
    await store.write("tok", 1000);
    expect(redis.values.get("dev:wx:")).toBe("tok");
  });
});