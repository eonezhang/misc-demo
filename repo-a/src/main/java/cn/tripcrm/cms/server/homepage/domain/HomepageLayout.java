package cn.tripcrm.cms.server.homepage.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 一个站点的一套首页版式（spec：不做多页面版式）。版式是有序模块列表，
 * 与模块参数一起构成聚合；模块顺序就是前台渲染顺序。
 * 从未编排过时以 {@link #empty(Long)} 表示（版本 0），与“已编排但没有任何模块”可区分。
 */
public final class HomepageLayout {

	private final Long id;
	private final Long siteId;
	private final List<HomepageModule> modules;
	private final long version;
	private final long updatedBy;
	private final Instant updatedAt;

	private HomepageLayout(Long id, Long siteId, List<HomepageModule> modules, long version,
			long updatedBy, Instant updatedAt) {
		this.id = id;
		this.siteId = Objects.requireNonNull(siteId, "siteId");
		this.modules = List.copyOf(Objects.requireNonNull(modules, "modules"));
		this.version = version;
		this.updatedBy = updatedBy;
		this.updatedAt = updatedAt;
	}

	public static HomepageLayout empty(Long siteId) {
		return new HomepageLayout(null, siteId, List.of(), 0, 0, null);
	}

	public static HomepageLayout create(Long siteId, List<HomepageModule> modules, long actorId,
			Instant createdAt) {
		return new HomepageLayout(null, siteId, modules, 1, actorId,
				Objects.requireNonNull(createdAt, "createdAt"));
	}

	public static HomepageLayout stored(Long id, Long siteId, List<HomepageModule> modules, long version,
			long updatedBy, Instant updatedAt) {
		return new HomepageLayout(Objects.requireNonNull(id, "id"), siteId, modules, version, updatedBy,
				Objects.requireNonNull(updatedAt, "updatedAt"));
	}

	/** 整版替换：只有携带的版本仍是当前版本才允许推进，否则抛出冲突（无自动合并）。 */
	public HomepageLayout revise(List<HomepageModule> newModules, long expectedVersion, long editorId,
			Instant editedAt) {
		if (expectedVersion != version) {
			throw new HomepageDomainException.VersionConflict(expectedVersion, version, updatedBy);
		}
		return new HomepageLayout(id, siteId, newModules, version + 1, editorId,
				Objects.requireNonNull(editedAt, "editedAt"));
	}

	/** 首次写入前的版本关：从未编排过时调用方必须带 0。 */
	public void requireInitialVersion(long expectedVersion) {
		if (expectedVersion != 0) {
			throw new HomepageDomainException.VersionConflict(expectedVersion, 0, null);
		}
	}

	public Long id() {
		return id;
	}

	public Long siteId() {
		return siteId;
	}

	public List<HomepageModule> modules() {
		return modules;
	}

	public long version() {
		return version;
	}

	public long updatedBy() {
		return updatedBy;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}
