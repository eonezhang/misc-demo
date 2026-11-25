package cn.tripcrm.cms.server.article.application;

import cn.tripcrm.cms.server.article.domain.Article;
import cn.tripcrm.cms.server.article.domain.LoadedArticle;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 提审前的硬校验：审核人看到的必须是能上线的完整内容。
 * 与保存草稿不同，这里不警告而是逐项拒绝——栏目缺失、正文引用的媒体不存在或不属于本站、
 * 标签数超过本站上限，三项一次全部说出来。
 */
@Component
public class SubmissionReadinessValidator {

	private final ArticleMediaReferences mediaReferences;
	private final TagRepository tags;
	private final SiteArticlePolicies policies;

	public SubmissionReadinessValidator(ArticleMediaReferences mediaReferences,
			TagRepository tags, SiteArticlePolicies policies) {
		this.mediaReferences = mediaReferences;
		this.tags = tags;
		this.policies = policies;
	}

	public List<SubmissionProblem> problems(Site site, LoadedArticle loaded) {
		Article article = loaded.article();
		List<SubmissionProblem> problems = new ArrayList<>();
		if (article.columnId() == null) {
			problems.add(SubmissionProblem.field("columnId", "COLUMN_REQUIRED"));
		}
		for (Long mediaId : mediaReferences.missingIds(site, loaded.revision().content().bodyHtml())) {
			problems.add(SubmissionProblem.media(mediaId));
		}
		int limit = policies.maxTagsPerArticle(site);
		if (tags.findArticleTags(site.id(), article.id()).size() > limit) {
			problems.add(SubmissionProblem.tagLimit(limit));
		}
		return problems;
	}
}
