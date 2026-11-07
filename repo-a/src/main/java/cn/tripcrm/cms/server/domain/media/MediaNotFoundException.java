package cn.tripcrm.cms.server.domain.media;

/** 本站内找不到这个媒体（含已被删除/停用、以及属于别的站点的 id）。 */
public class MediaNotFoundException extends RuntimeException {

	private final Long mediaId;

	public MediaNotFoundException(Long mediaId) {
		super("media " + mediaId + " does not exist in this site");
		this.mediaId = mediaId;
	}

	public Long mediaId() {
		return mediaId;
	}
}
