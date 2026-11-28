package cn.tripcrm.cms.server.homepage.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 一个站点的一套首页版式（spec：不做多页面版式）。版式是有序模块列表，
 * 与模块参数一起构成聚合；模块顺序就是前台渲染顺序。
 * 从未编排过时以 {@link #empty(Long)} 表示（版本 0），与“已编排但没有任何模块”可区分。
 * 规范构造器供持久化映射还原；新建请使用 {@link #create}。
 */
public record HomepageLayout(Long id, Long siteId, List<HomepageModule> modules, long version,
		long updatedBy, Instant updatedAt) {

	public HomepageLayout {
		Objects.requireNonNull(siteId, "siteId");
		modules = List.copyOf(Objects.requireNonNull(modules, "modules"));
	}

	public static HomepageLayout empty(Long siteId) {
		return new HomepageLayout(null, siteId, List.of(), 0, 0, null);
	}

	public static HomepageLayout create(Long siteId, List<HomepageModule> modules, long actorId,
			Instant createdAt) {
		return new HomepageLayout(null, siteId, modules, 1, actorId,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	/** 整版替换：只有携带的版本仍是当前版本才允许推进，否则抛出冲突（无自动合并）。 */
	public HomepageLayout revise(List<HomepageModule> newModules, long expectedVersion, long editorId,
			Instant editedAt) {
		if (expectedVersion != version) {
			throw new BusinessException(HomepageErrorCode.HOMEPAGE_VERSION_CONFLICT, version, updatedBy);
		}
		return new HomepageLayout(id, siteId, newModules, version + 1, editorId,
				Objects.requireNonNull(editedAt, "editedAt"));
	}

	/** 首次写入前的版本关：从未编排过时调用方必须带 0。 */
	public void requireInitialVersion(long expectedVersion) {
		if (expectedVersion != 0) {
			throw new BusinessException(HomepageErrorCode.HOMEPAGE_VERSION_CONFLICT, 0L, null);
		}
	}
}
