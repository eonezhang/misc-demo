package cn.tripcrm.cms.server.domain.article;

/** slug 站点内唯一（只覆盖未删除的文章）；撞车由数据库唯一索引裁定，翻译成 409。 */
public class ArticleSlugConflictException extends RuntimeException {

	private final String slug;

	public ArticleSlugConflictException(String slug) {
		super("slug already exists in this site: " + slug);
		this.slug = slug;
	}

	public String slug() {
		return slug;
	}
}
