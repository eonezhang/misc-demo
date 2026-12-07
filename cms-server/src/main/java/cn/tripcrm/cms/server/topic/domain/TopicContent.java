package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record TopicContent(String title, String slug, String summary, Long coverMediaId,
		TopicPresentation presentation, List<Section> sections, TopicSeoMetadata seo) {
	public TopicContent {
		title = title == null ? "" : title.strip();
		summary = summary == null ? "" : summary.strip();
		if (title.length() > 200 || summary.length() > 2000)
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "textTooLong");
		presentation = presentation == null ? new TopicPresentation(null, null) : presentation;
		sections = sections == null ? List.of() : List.copyOf(sections);
		seo = seo == null ? new TopicSeoMetadata(null, null, null, null) : seo;
		if (sections.size() > 50 || sections.stream().flatMap(s -> s.blocks().stream()).count() > 100
				|| sections.stream().flatMap(s -> s.blocks().stream()).filter(ContentBlock.ArticleList.class::isInstance)
					.map(ContentBlock.ArticleList.class::cast).mapToLong(b -> b.articleIds().size()).sum() > 200
				|| sections.stream().flatMap(s -> s.blocks().stream()).filter(ContentBlock.RichText.class::isInstance)
				.map(ContentBlock.RichText.class::cast).mapToInt(b -> b.bodyMarkdown().length()).sum() > 100000)
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "documentLimitExceeded");
		Set<String> keys = new LinkedHashSet<>();
		sections.forEach(s -> { if (!keys.add(s.key())) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "duplicateKey");
			s.blocks().forEach(b -> { if (!keys.add(b.key())) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "duplicateKey"); }); });
	}
	public static TopicContent empty() { return new TopicContent("", null, "", null, null, List.of(), null); }
	public TopicContent withSlug(String value) { return new TopicContent(title, value, summary, coverMediaId, presentation, sections, seo); }
	public List<ContentBlock> blocks() { return sections.stream().flatMap(s -> s.blocks().stream()).toList(); }
}
