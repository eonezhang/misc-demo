package cn.tripcrm.cms.server.tag.interfaces.dto;

import cn.tripcrm.cms.server.tag.application.TagVocabulary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** 词表响应：含停用标签的完整列表 + 本站每篇标签数上限的有效值。 */
@Schema(description = "站点标签词表响应")
public record TagVocabularyResponse(
		@Schema(description = "全量标签列表（含停用标签）")
		List<TagResponse> items,
		@Schema(description = "当前站点单篇文章允许绑定的标签数量上限", example = "10")
		int maxTagsPerArticle) {

	public static TagVocabularyResponse of(TagVocabulary vocabulary) {
		return new TagVocabularyResponse(vocabulary.items().stream().map(TagResponse::of).toList(),
				vocabulary.maxTagsPerArticle());
	}
}
