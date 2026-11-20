package cn.tripcrm.cms.server.tag.interfaces.dto;

import cn.tripcrm.cms.server.tag.application.TagSnapshot;
import cn.tripcrm.cms.server.tag.domain.Tag;
import io.swagger.v3.oas.annotations.media.Schema;

/** 单个标签的响应；引用数用于治理（合并转移、删除保护）与"引用即时可见"的可观察断言。 */
@Schema(description = "标签明细响应")
public record TagResponse(
		@Schema(description = "标签 ID", example = "101")
		Long id,
		@Schema(description = "标签名称", example = "Spring Boot")
		String name,
		@Schema(description = "是否启用", example = "true")
		boolean enabled,
		@Schema(description = "当前版本号（乐观锁）", example = "1")
		long version,
		@Schema(description = "当前引用该标签的文章总数", example = "5")
		int referenceCount) {

	public static TagResponse of(TagSnapshot snapshot) {
		Tag tag = snapshot.tag();
		return new TagResponse(tag.id(), tag.name(), tag.enabled(), tag.version(),
				snapshot.referenceCount());
	}
}
