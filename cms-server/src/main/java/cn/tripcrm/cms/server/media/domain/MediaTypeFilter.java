package cn.tripcrm.cms.server.media.domain;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** 按大类（IMAGE/AUDIO/VIDEO）或具体格式解析媒体筛选类型集合。 */
public final class MediaTypeFilter {

	private MediaTypeFilter() {
	}

	public static Set<MediaType> parse(String rawType) {
		if (rawType == null || rawType.isBlank()) {
			return Set.of();
		}
		String stripped = rawType.strip();
		for (MediaCategory category : MediaCategory.values()) {
			if (category.name().equalsIgnoreCase(stripped)) {
				return Arrays.stream(MediaType.values())
						.filter(mediaType -> mediaType.category() == category)
						.collect(Collectors.toUnmodifiableSet());
			}
		}
		return MediaType.byCode(stripped).map(Set::of).orElse(Set.of());
	}
}
