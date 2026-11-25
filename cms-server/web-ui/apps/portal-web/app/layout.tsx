import type { Metadata } from "next";
import type { ReactNode } from "react";

import "./globals.css";

// oxlint-disable-next-line react/only-export-components -- Next.js 要求 layout 同时导出 metadata。
export const metadata: Metadata = {
  title: "静态 SEO 前台",
  description: "Site 公开只读视图",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="zh-CN">
      <body>{children}</body>
    </html>
  );
}
