package cn.tripcrm.cms.server.domain.tag;

/** 归一化名称在站点内已存在（改名撞名或并发创建时落败的一方）。 */
public class TagNormalizedNameConflictException extends RuntimeException {

	private final String normalizedName;

	public TagNormalizedNameConflictException(String normalizedName) {
		super("a tag with normalized name '" + normalizedName + "' already exists in this site");
		this.normalizedName = normalizedName;
	}

	public String normalizedName() {
		return normalizedName;
	}
}
