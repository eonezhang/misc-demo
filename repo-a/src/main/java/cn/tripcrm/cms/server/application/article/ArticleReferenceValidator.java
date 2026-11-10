package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.ArticleDomainException;

import cn.tripcrm.cms.server.domain.column.ColumnRepository;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import org.springframework.stereotype.Component;

/**
 * 结构性引用必须先指向本站真实存在的实体：栏目、封面、SEO 分享图。
 * 正文里的媒体引用只算软引用（保存草稿只给警告），因此不在这里。
 */
@Component
public class ArticleReferenceValidator {

	private final ColumnRepository columns;
	private final MediaAssetRepository media;

	public ArticleReferenceValidator(ColumnRepository columns, MediaAssetRepository media) {
		this.columns = columns;
		this.media = media;
	}

	public void validate(Site site, ArticleCommand command) {
		if (command.columnId() != null && columns.findInSite(site.id(), command.columnId()).isEmpty()) {
			throw new ArticleDomainException.InvalidData("columnId", "COLUMN_NOT_FOUND");
		}
		requireMedia(site, command.coverMediaId(), "coverMediaId");
		if (command.seo() != null) {
			requireMedia(site, command.seo().shareImageMediaId(), "seoShareImageMediaId");
		}
	}

	private void requireMedia(Site site, Long mediaId, String field) {
		if (mediaId != null && media.findInSite(site.id(), mediaId).isEmpty()) {
			throw new ArticleDomainException.InvalidData(field, "MEDIA_NOT_FOUND");
		}
	}
}
