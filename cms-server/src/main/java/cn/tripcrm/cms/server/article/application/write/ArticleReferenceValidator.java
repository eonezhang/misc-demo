package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.application.dto.ArticleCommand;
import cn.tripcrm.cms.server.article.domain.error.ArticleErrorCode;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.media.application.PublicMediaUrls;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 结构性引用必须先指向本站真实存在的实体：栏目、封面、SEO 分享图。
 * 正文里的媒体引用只算软引用（保存草稿只给警告），因此不在这里。
 */
@Component
public class ArticleReferenceValidator {

	private final ColumnRepository columns;
	private final PublicMediaUrls mediaUrls;

	public ArticleReferenceValidator(ColumnRepository columns, PublicMediaUrls mediaUrls) {
		this.columns = columns;
		this.mediaUrls = mediaUrls;
	}

	public void validate(Site site, ArticleCommand command) {
		if (command.columnId() != null && columns.findInSite(site.id(), command.columnId()).isEmpty()) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"columnId", "COLUMN_NOT_FOUND");
		}
		Long shareImageId = command.seo() == null ? null : command.seo().shareImageMediaId();
		if (command.coverMediaId() == null && shareImageId == null) {
			return;
		}
		List<Long> mediaRefs = new ArrayList<>(2);
		if (command.coverMediaId() != null) {
			mediaRefs.add(command.coverMediaId());
		}
		if (shareImageId != null) {
			mediaRefs.add(shareImageId);
		}
		Set<Long> missing = mediaUrls.findMissingIds(site, mediaRefs);
		if (command.coverMediaId() != null && missing.contains(command.coverMediaId())) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"coverMediaId", "MEDIA_NOT_FOUND");
		}
		if (shareImageId != null && missing.contains(shareImageId)) {
			throw BusinessException.invalidField(ArticleErrorCode.INVALID_ARTICLE_REQUEST,
					"seoShareImageMediaId", "MEDIA_NOT_FOUND");
		}
	}
}
