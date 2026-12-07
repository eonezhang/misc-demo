package cn.tripcrm.cms.server.article.application.write;

import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.tag.application.TagAdministration;
import cn.tripcrm.cms.server.tag.domain.Tag;
import cn.tripcrm.cms.server.tag.domain.TagRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文章标签解析、上限守卫与挂载协调者（从 ArticleAdministration 拆出以保持单一职责）。
 */
@Component
public class ArticleTagAttachment {

	private final TagRepository tags;
	private final TagAdministration tagAdministration;
	private final SiteArticleSettings settings;

	public ArticleTagAttachment(TagRepository tags, TagAdministration tagAdministration,
			SiteArticleSettings settings) {
		this.tags = tags;
		this.tagAdministration = tagAdministration;
		this.settings = settings;
	}

	public List<Tag> attach(Site site, String siteCode, long actorId, long articleId, List<String> tagNames) {
		List<Tag> attached = resolve(site, siteCode, actorId, tagNames);
		tags.replaceArticleTags(site.id(), articleId, tagIds(attached));
		return attached;
	}

	public List<Tag> updateOrKeep(Site site, String siteCode, long actorId, long articleId, List<String> tagNames) {
		if (tagNames == null) {
			return tags.findArticleTags(site.id(), articleId);
		}
		return attach(site, siteCode, actorId, articleId, tagNames);
	}

	public List<Tag> findAttached(Site site, long articleId) {
		return tags.findArticleTags(site.id(), articleId);
	}

	private List<Tag> resolve(Site site, String siteCode, long actorId, List<String> tagNames) {
		if (tagNames == null || tagNames.isEmpty()) {
			return List.of();
		}
		List<Tag> resolved = tagAdministration.resolveForAttachment(siteCode, actorId, tagNames);
		settings.tagLimit(site).verifyAttachmentCount(resolved.size());
		return resolved;
	}

	private static List<Long> tagIds(List<Tag> attached) {
		return attached.stream().map(Tag::id).toList();
	}
}
