package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.article.domain.value.SubmissionProblem;
import cn.tripcrm.cms.server.article.domain.SubmissionReadiness;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * 提审前的硬校验：采集外部媒体引用、已挂载标签数与站点上限，
 * 再交由 {@link SubmissionReadiness} 领域策略一次裁定全部缺失项。
 */
@Component
public class SubmissionReadinessValidator {

	private final ArticleMediaReferences mediaReferences;
	private final TagRepository tags;
	private final SiteArticleSettings settings;

	public SubmissionReadinessValidator(ArticleMediaReferences mediaReferences,
			TagRepository tags, SiteArticleSettings settings) {
		this.mediaReferences = mediaReferences;
		this.tags = tags;
		this.settings = settings;
	}

	public List<SubmissionProblem> problems(Site site, LoadedArticle loaded) {
		Set<Long> missingMedia = mediaReferences.missingIds(site, loaded.revision().content().bodyHtml());
		int tagCount = tags.findArticleTags(site.id(), loaded.article().id()).size();
		return SubmissionReadiness.evaluate(loaded.article(), missingMedia, tagCount, settings.tagLimit(site));
	}
}
