package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import java.util.List;

/** SEO 四项；留空时由领域按固定规则兜底，兜底模板不作为可配字符串暴露。 */
public record ArticleSeoRequest(String title, String description, List<String> keywords,
		Long shareImageMediaId) {
}
