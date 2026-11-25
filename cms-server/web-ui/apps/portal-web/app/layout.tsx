import type { Metadata } from "next";
import type { ReactNode } from "react";

import "./globals.css";

// oxlint-disable-next-line react/only-export-components -- Next.js 要求 layout 同时导出 metadata。
export const metadata: Metadata = {
  title: "内容站点",
  description: "站点公开内容与文章",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="zh-CN">
      <body>{children}</body>
    </html>
  );
}
