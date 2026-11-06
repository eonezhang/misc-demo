package cn.tripcrm.cms.server.application.article;

import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleBodyRenderer;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 提审前的硬校验：审核人看到的必须是能上线的完整内容。
 * 与保存草稿不同，这里不警告而是逐项拒绝——栏目缺失、正文引用的媒体不存在或不属于本站、
 * 标签数超过本站上限，三项一次全部说出来。
 *
 * <p>媒体本期只有"存在与否"这一种可观察状态（删除保护在工单 14），因此"未停用"暂时等价于存在。
 */
@Component
public class SubmissionReadinessValidator {

	private final ArticleBodyRenderer renderer;
	private final MediaAssetRepository media;
	private final TagRepository tags;
	private final SiteArticlePolicies policies;

	public SubmissionReadinessValidator(ArticleBodyRenderer renderer, MediaAssetRepository media,
			TagRepository tags, SiteArticlePolicies policies) {
		this.renderer = renderer;
		this.media = media;
		this.tags = tags;
		this.policies = policies;
	}

	public List<SubmissionProblem> problems(Site site, LoadedArticle loaded) {
		Article article = loaded.article();
		List<SubmissionProblem> problems = new ArrayList<>();
		if (article.columnId() == null) {
			problems.add(SubmissionProblem.field("columnId", "COLUMN_REQUIRED"));
		}
		for (Long mediaId : renderer.mediaIdsIn(loaded.revision().content().bodyHtml())) {
			if (media.findInSite(site.id(), mediaId).isEmpty()) {
				problems.add(SubmissionProblem.media(mediaId));
			}
		}
		int limit = policies.maxTagsPerArticle(site);
		if (tags.findArticleTags(site.id(), article.id()).size() > limit) {
			problems.add(SubmissionProblem.tagLimit(limit));
		}
		return problems;
	}
}
