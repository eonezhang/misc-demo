package cn.tripcrm.cms.server.article.domain.value;

/** 留空 SEO 字段后由固定规则算出的有效值；它不是一个可配置的模板。 */
public record EffectiveSeo(String title, String description) {
}
