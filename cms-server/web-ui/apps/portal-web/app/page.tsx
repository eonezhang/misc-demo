import { notFound } from "next/navigation";

// 根路径不直接对外：站点由 Host 重写到 /{siteCode}，直接访问根路径视为不存在。
export default function RootPage() {
  notFound();
}
