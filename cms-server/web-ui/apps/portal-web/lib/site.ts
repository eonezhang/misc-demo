/**
 * Host → siteCode 的集中解析。只做纯计算，不读请求对象；proxy.ts 与页面生成器共用，
 * 因此这里的逻辑可以脱离 Next 运行时用 node:test 覆盖。
 */

/** 规范化后的 Host 到 siteCode 的映射。 */
export type SiteMap = Readonly<Record<string, string>>;

const PORT_SUFFIX = /:\d+$/;

/**
 * 规范化 Host：去端口、小写、去尾部点、trim。空值返回空串。
 * "Huatian.Example.Test.:443" → "huatian.example.test"
 */
export function normalizeHost(raw: string | null | undefined): string {
  if (!raw) {
    return "";
  }
  let host = raw.trim().toLowerCase();
  if (!host) {
    return "";
  }
  host = host.replace(PORT_SUFFIX, "");
  while (host.endsWith(".")) {
    host = host.slice(0, -1);
  }
  return host;
}

/**
 * 解析 PORTAL_SITE_MAP（{ "host": "siteCode" }）。
 *
 * 格式错误时安全降级为空映射并调用一次 log，不抛异常——静态配置被写坏时，
 * 前台应当整体 404，而不是让进程在启动阶段崩掉。
 */
export function parseSiteMap(
  raw: string | null | undefined,
  log: (message: string) => void = (message) => console.error(message),
): SiteMap {
  if (!raw || !raw.trim()) {
    return {};
  }

  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    log("PORTAL_SITE_MAP 不是合法 JSON，已降级为空站点映射");
    return {};
  }

  if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) {
    log("PORTAL_SITE_MAP 必须是 host 到 siteCode 的 JSON 对象，已降级为空站点映射");
    return {};
  }

  const map: Record<string, string> = {};
  for (const [host, siteCode] of Object.entries(parsed)) {
    const normalizedHost = normalizeHost(host);
    if (!normalizedHost || typeof siteCode !== "string") {
      continue;
    }
    const code = siteCode.trim();
    if (code) {
      map[normalizedHost] = code;
    }
  }
  return map;
}

/** 按 Host 查 siteCode；未知 Host 返回 undefined。 */
export function resolveSiteCode(host: string | null | undefined, map: SiteMap): string | undefined {
  const normalized = normalizeHost(host);
  if (!normalized) {
    return undefined;
  }
  return map[normalized];
}

/** 映射里出现过的站点，去重排序后供 generateStaticParams 使用。 */
export function siteCodes(map: SiteMap): string[] {
  return [...new Set(Object.values(map))].sort();
}

/** 构建期必须至少有一个有效站点，否则禁止生成无法服务已知 Host 的产物。 */
export function requireSiteCodes(map: SiteMap): string[] {
  const codes = siteCodes(map);
  if (codes.length === 0) {
    throw new Error("PORTAL_SITE_MAP 未配置或没有有效映射，无法生成站点静态参数");
  }
  return codes;
}

/** 本地直连验证：只有 localhost / 127.0.0.1（可含端口）走路径自带 siteCode 的放行分支。 */
export function isLocalDevHost(host: string | null | undefined): boolean {
  const normalized = normalizeHost(host);
  return normalized === "localhost" || normalized === "127.0.0.1";
}

/**
 * 应用自身 public/ 下的共享静态资源：回退占位图与 favicon。
 * 这些路径与站点无关，必须对所有 Host 直接放行，否则会被重写成
 * /{siteCode}/assets/... 而 404。
 */
export function isPublicAssetPath(pathname: string): boolean {
  return pathname.startsWith("/assets/") || pathname === "/favicon.ico";
}

/** 路径第一段是否已经是已知 siteCode（仅本地直连时用于放行）。 */
export function isDirectDevPath(pathname: string, map: SiteMap): boolean {
  const firstSegment = pathname.split("/")[1] ?? "";
  if (!firstSegment) {
    return false;
  }
  return Object.values(map).includes(firstSegment);
}

/**
 * 应用使用的站点映射：进程启动时读一次环境变量。
 * 测试与页面生成器通过参数注入映射，不依赖这个常量。
 */
export const siteMap: SiteMap = parseSiteMap(process.env.PORTAL_SITE_MAP);
