package cn.tripcrm.cms.server.domain.media;

import java.time.Instant;
import java.util.Set;

/**
 * 媒体库筛选条件（工单 07）：类型集合、原始文件名模糊、上传者、时间区间。
 * 类型为空集合表示不限；所有本站后台账号共享同一媒体库，因此条件里没有"归属人"隔离，
 * 只有留痕用的 uploaderId 过滤。
 */
public record MediaFilter(Set<MediaType> types, String filenameContains, Long uploaderId,
		Instant createdFrom, Instant createdTo) {

	public MediaFilter {
		types = types == null ? Set.of() : Set.copyOf(types);
		filenameContains = (filenameContains == null || filenameContains.isBlank()) ? null : filenameContains;
	}
}
