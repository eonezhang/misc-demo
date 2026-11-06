package cn.tripcrm.cms.server.domain.tag;

/** 仍有文章引用这个标签：禁止物理删除，只能停用（历史文章保留）。 */
public class TagHasReferencesException extends RuntimeException {

	private final Long tagId;

	public TagHasReferencesException(Long tagId) {
		super("tag " + tagId + " is still referenced and can only be deactivated");
		this.tagId = tagId;
	}

	public Long tagId() {
		return tagId;
	}
}
