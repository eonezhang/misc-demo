package cn.tripcrm.cms.server.domain.tag;

/** 本站内找不到这个标签。跨站点视角由成员关系先一步挡成 404（SITE_NOT_FOUND）。 */
public class TagNotFoundException extends RuntimeException {

	private final Long tagId;

	public TagNotFoundException(Long tagId) {
		super("tag " + tagId + " does not exist in this site");
		this.tagId = tagId;
	}

	/** 前台按归一化名称（tagSlug）定位不到标签时使用；与 id 版一样是 404。 */
	public TagNotFoundException(String tagSlug) {
		super("tag '" + tagSlug + "' does not exist in this site");
		this.tagId = null;
	}

	public Long tagId() {
		return tagId;
	}
}
