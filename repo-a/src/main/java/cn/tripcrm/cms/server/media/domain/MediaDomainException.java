package cn.tripcrm.cms.server.media.domain;

public abstract sealed class MediaDomainException extends RuntimeException
		permits MediaDomainException.NotFound, MediaDomainException.HasReferences, MediaRejectedException {

	protected MediaDomainException(String message) {
		super(message);
	}

	/** 本站内找不到这个媒体（含已被删除/停用、以及属于别的站点的 id）：统一 404。 */
	public static final class NotFound extends MediaDomainException {
		private final Long mediaId;

		public NotFound(Long mediaId) {
			super("media " + mediaId + " does not exist in this site");
			this.mediaId = mediaId;
		}

		public Long mediaId() {
			return mediaId;
		}
	}

	/** 媒体仍被某份 Revision 或 PublishedVersion 引用：409，绝不删出坏图。 */
	public static final class HasReferences extends MediaDomainException {
		private final Long mediaId;

		public HasReferences(Long mediaId) {
			super("media " + mediaId + " is still referenced and cannot be deleted");
			this.mediaId = mediaId;
		}

		public Long mediaId() {
			return mediaId;
		}
	}
}
