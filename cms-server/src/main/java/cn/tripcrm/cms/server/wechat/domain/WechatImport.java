package cn.tripcrm.cms.server.wechat.domain;

import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 一条导入意图与结果：创建同步任务时同事务落库（articleId 为空），任务成功后回填。
 * dedupeKey 与任务的 dedupeKey 相同，后台执行器据此取回导入选项。
 */
public record WechatImport(Long id, Long siteId, WechatRemoteSource source, String sourceId,
		String dedupeKey, Long articleId, String sourceHash, String requestedSlug, Long columnId,
		List<String> tagNames, long createdBy, Instant createdAt) {

	public WechatImport {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(source, "source");
		Objects.requireNonNull(sourceId, "sourceId");
		Objects.requireNonNull(dedupeKey, "dedupeKey");
		Objects.requireNonNull(createdAt, "createdAt");
		tagNames = tagNames == null ? List.of() : List.copyOf(tagNames);
	}

	public WechatImport complete(long articleId, String hash, Instant ignoredAt) {
		return new WechatImport(id, siteId, source, sourceId, dedupeKey, articleId, hash,
				requestedSlug, columnId, tagNames, createdBy, createdAt);
	}
}
