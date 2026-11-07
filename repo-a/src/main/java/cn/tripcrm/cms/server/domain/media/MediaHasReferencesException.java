package cn.tripcrm.cms.server.domain.media;

/** 媒体仍被某份 Revision 或 PublishedVersion 引用：引用即禁删（spec §媒体与存储）。 */
public class MediaHasReferencesException extends RuntimeException {

	private final Long mediaId;

	public MediaHasReferencesException(Long mediaId) {
		super("media " + mediaId + " is still referenced and cannot be deleted");
		this.mediaId = mediaId;
	}

	public Long mediaId() {
		return mediaId;
	}
}
