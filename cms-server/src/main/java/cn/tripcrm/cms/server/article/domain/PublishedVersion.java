package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import java.time.Instant;
import java.util.Objects;

/**
 * 当前对站点前台生效的那份内容（GLOSSARY: PublishedVersion）。
 * 由审核通过时从被认可的 {@link Revision} 原样冻结产生——Markdown 与 HTML 一起冻住，
 * 因此读路径只做地址拼装，不再渲染（ADR-0003）；之后再编辑 Revision 不会改变它。
 * 不可变，且不含任何框架类型。
 */
public record PublishedVersion(Long id, Long siteId, Long articleId, Long revisionId,
		ArticleContent content, Instant publishedAt) {

	public PublishedVersion {
		Objects.requireNonNull(siteId, "siteId");
		Objects.requireNonNull(articleId, "articleId");
		Objects.requireNonNull(revisionId, "revisionId");
		Objects.requireNonNull(content, "content");
		Objects.requireNonNull(publishedAt, "publishedAt");
	}

	/** 认可那一刻的冻结：内容逐字取自被认可的 Revision。 */
	public static PublishedVersion freeze(Long siteId, Long articleId, Long revisionId, ArticleContent content,
			Instant publishedAt) {
		return new PublishedVersion(null, siteId, articleId, revisionId, content, publishedAt);
	}
}
