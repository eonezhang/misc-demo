package cn.tripcrm.cms.server.domain.tag;

/** 本站内找不到这个标签。跨站点视角由成员关系先一步挡成 404（SITE_NOT_FOUND）。 */
public class TagNotFoundException extends RuntimeException {

	private final Long tagId;

	public TagNotFoundException(Long tagId) {
		super("tag " + tagId + " does not exist in this site");
		this.tagId = tagId;
	}

	public Long tagId() {
		return tagId;
	}
}
