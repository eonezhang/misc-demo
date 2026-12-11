import { randomUUID } from "node:crypto";

/**
 * token 的存放处。集群里所有节点共享同一个 store 时，锁保证只有一个人去刷。
 * 不传 store 时用进程内内存实现，语义等同于单机。
 */
export interface TokenStore {
  /** 读当前 token；没有或已过期返回 null。 */
  read(): Promise<string | null>;
  /** 写入 token，ttlMs 后自动消失。 */
  write(token: string, ttlMs: number): Promise<void>;
  /** 丢弃 token（上游说它无效时）。 */
  clear(): Promise<void>;
  /** 抢刷新权；拿到返回释放函数，抢不到返回 null。释放函数只删自己的锁。 */
  tryLock(ttlMs: number): Promise<(() => Promise<void>) | null>;
}

/** 进程内实现：单机或测试用。多实例之间不共享，集群里请换 Redis。 */
export const memoryTokenStore = (): TokenStore => {
  let token: string | null = null;
  let tokenExpiresAt = 0;
  let lockOwner: string | null = null;
  let lockExpiresAt = 0;

  return {
    async read() {
      return token !== null && Date.now() < tokenExpiresAt ? token : null;
    },
    async write(value, ttlMs) {
      token = value;
      tokenExpiresAt = Date.now() + ttlMs;
    },
    async clear() {
      token = null;
      tokenExpiresAt = 0;
    },
    async tryLock(ttlMs) {
      if (lockOwner !== null && Date.now() < lockExpiresAt) return null;
      const owner = randomUUID();
      lockOwner = owner;
      lockExpiresAt = Date.now() + ttlMs;
      return async () => {
        if (lockOwner === owner) {
          lockOwner = null;
          lockExpiresAt = 0;
        }
      };
    },
  };
};

/**
 * ioredis 的命令形式（node-redis v4 的 set 要传 options 对象，不兼容）。
 * 用 any 是让实例能直接传进来，不必为两个库各写一份适配。
 */
export interface RedisLike {
  get(key: string): Promise<string | null>;
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  set(...args: any[]): Promise<any>;
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  del(...args: any[]): Promise<any>;
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  eval(...args: any[]): Promise<any>;
}

/** 只有自己还持锁时才删，避免锁超时后误删别人的锁。 */
const RELEASE_SCRIPT =
  'if redis.call("get", KEYS[1]) == ARGV[1] then return redis.call("del", KEYS[1]) else return 0 end';

export interface RedisTokenStoreOptions {
  /** key 前缀，默认 spider:wechat:token:。多个环境共用同一个 Redis 时用它隔离。 */
  prefix?: string;
}

/** Redis 共享 token 缓存；SET NX PX 当锁，Lua 校验 owner 后释放。 */
export const createRedisTokenStore = (redis: RedisLike, options: RedisTokenStoreOptions = {}): TokenStore => {
  const prefix = options.prefix ?? "spider:wechat:token:";
  const lockKey = `${prefix}lock`;

  return {
    read: () => redis.get(prefix),
    async write(value, ttlMs) {
      await redis.set(prefix, value, "PX", ttlMs);
    },
    async clear() {
      await redis.del(prefix);
    },
    async tryLock(ttlMs) {
      const owner = randomUUID();
      const acquired = await redis.set(lockKey, owner, "PX", ttlMs, "NX");
      if (acquired !== "OK") return null;
      return async () => {
        await redis.eval(RELEASE_SCRIPT, 1, lockKey, owner);
      };
    },
  };
};