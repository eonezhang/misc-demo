import { serializeJsonLd } from "../lib/seo";

type JsonLdProps = {
  data: unknown;
};

/**
 * 结构化数据输出。serializeJsonLd 会把 "<" 转义成 \u003c，
 * 因此即使字段值含有 "</script>" 也无法提前闭合脚本标签。
 */
export function JsonLd({ data }: JsonLdProps) {
  return (
    <script
      type="application/ld+json"
      dangerouslySetInnerHTML={{ __html: serializeJsonLd(data) }}
    />
  );
}
