import type { ReactNode } from "react";

import "@/app/globals.css";

const themeBootScript = `
(() => {
  try {
    const stored = localStorage.getItem('zhijian-theme');
    const preference = stored === 'light' || stored === 'dark' ? stored : 'system';
    const resolved = preference === 'system'
      ? (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')
      : preference;
    document.documentElement.dataset.themePref = preference;
    document.documentElement.dataset.themeResolved = resolved;
  } catch {
    document.documentElement.dataset.themeResolved = matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }
})();
`;

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="zh-CN" suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: themeBootScript }} />
      </head>
      <body>{children}</body>
    </html>
  );
}
