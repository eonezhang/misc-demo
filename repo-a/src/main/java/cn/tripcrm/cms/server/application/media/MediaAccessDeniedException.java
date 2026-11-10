package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.application.security.SiteAccessDeniedException;

/** 是本站成员，但角色不持有 media:upload：403。 */
public class MediaAccessDeniedException extends SiteAccessDeniedException {

	public MediaAccessDeniedException() {
		super("the staff account does not hold the media:upload permission");
	}
}
