import { NextResponse, type NextRequest, type ProxyConfig } from "next/server";

import {
  isDirectDevPath,
  isLocalDevHost,
  isPublicAssetPath,
  resolveSiteCode,
  siteMap,
} from "./lib/site";

/**
 * 把 Host 映射成内部 siteCode 路径。
 *
 * 重写后缓存键落在 /{siteCode}/... 这类静态路径上，页面不读 headers()/cookies()，
 * 因此 ISR 仍然生效。未知 Host 直接 404，不暴露不存在的 Site。
 *
 * 本地直连（localhost / 127.0.0.1）且路径已以已知 siteCode 开头时原样放行，
 * 用于 http://localhost:3000/huatian 这类开发验证；其他 Host 一律严格映射。
 *
 * 共享静态资源（/assets/**、/favicon.ico）在重写之前直接放行：它们来自应用自身的
 * public/，与站点无关；否则会被重写成 /{siteCode}/assets/... 而 404。
 */
export default function proxy(request: NextRequest): NextResponse {
  const host = request.headers.get("host") ?? "";
  const pathname = request.nextUrl.pathname;

  if (isPublicAssetPath(pathname)) {
    return NextResponse.next();
  }

  if (isLocalDevHost(host) && isDirectDevPath(pathname, siteMap)) {
    return NextResponse.next();
  }

  const siteCode = resolveSiteCode(host, siteMap);
  if (!siteCode) {
    return new NextResponse("Not Found", {
      status: 404,
      headers: { "content-type": "text/plain; charset=utf-8" },
    });
  }

  const url = request.nextUrl.clone();
  url.pathname = pathname === "/" ? "/" + siteCode : "/" + siteCode + pathname;
  return NextResponse.rewrite(url);
}

export const config: ProxyConfig = {
  matcher: ["/((?!_next|favicon.ico).*)"],
};
