package cn.tripcrm.cms.server.media.application;

import cn.tripcrm.cms.server.common.security.SiteAccessDeniedException;

/** 是本站成员，但角色不持有 media:upload：403。 */
public class MediaAccessDeniedException extends SiteAccessDeniedException {

	public MediaAccessDeniedException() {
		super("the staff account does not hold the media:upload permission");
	}
}
