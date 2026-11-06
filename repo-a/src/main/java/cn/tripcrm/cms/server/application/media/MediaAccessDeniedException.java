package cn.tripcrm.cms.server.application.media;

/** 是本站成员，但角色不持有 media:upload：403。 */
public class MediaAccessDeniedException extends RuntimeException {

	public MediaAccessDeniedException() {
		super("the staff account does not hold the media:upload permission");
	}
}
