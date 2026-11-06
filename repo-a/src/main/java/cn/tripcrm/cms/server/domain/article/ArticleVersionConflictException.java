package cn.tripcrm.cms.server.domain.article;

/**
 * 乐观锁冲突：别人已经改过这篇文章。领域只知道账号 id，用户名由应用层补上，
 * 因此 409 的响应能直接告诉调用方"对方是谁、版本走到哪了"。
 */
public class ArticleVersionConflictException extends RuntimeException {

	private final long expectedVersion;
	private final long currentVersion;
	private final Long lastModifiedBy;

	public ArticleVersionConflictException(long expectedVersion, long currentVersion, Long lastModifiedBy) {
		super("expected version " + expectedVersion + " but the article is at " + currentVersion);
		this.expectedVersion = expectedVersion;
		this.currentVersion = currentVersion;
		this.lastModifiedBy = lastModifiedBy;
	}

	public long expectedVersion() {
		return expectedVersion;
	}

	public long currentVersion() {
		return currentVersion;
	}

	public Long lastModifiedBy() {
		return lastModifiedBy;
	}
}
