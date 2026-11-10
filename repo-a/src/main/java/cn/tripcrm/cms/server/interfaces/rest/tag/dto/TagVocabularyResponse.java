package cn.tripcrm.cms.server.interfaces.rest.tag.dto;

import cn.tripcrm.cms.server.application.tag.TagVocabulary;

import java.util.List;

/** 词表响应：含停用标签的完整列表 + 本站每篇标签数上限的有效值。 */
public record TagVocabularyResponse(List<TagResponse> items, int maxTagsPerArticle) {

	public static TagVocabularyResponse of(TagVocabulary vocabulary) {
		return new TagVocabularyResponse(vocabulary.items().stream().map(TagResponse::of).toList(),
				vocabulary.maxTagsPerArticle());
	}
}
