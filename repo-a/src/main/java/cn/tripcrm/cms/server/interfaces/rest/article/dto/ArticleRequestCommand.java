package cn.tripcrm.cms.server.interfaces.rest.article.dto;

import cn.tripcrm.cms.server.application.article.ArticleCommand;

import java.util.List;

/** 两个文章请求体共用的字段契约：只负责把 HTTP DTO 翻成应用命令，不承载业务判断。 */
public interface ArticleRequestCommand {

	Long expectedVersion();

	String title();

	String slug();

	Long columnId();

	List<String> tagNames();

	String summary();

	String bodyMarkdown();

	Long coverMediaId();

	String accessPolicy();

	ArticleSeoRequest seo();

	default ArticleCommand toApplicationCommand() {
		return new ArticleCommand(expectedVersion(), title(), slug(), columnId(), tagNames(), summary(),
				bodyMarkdown(), coverMediaId(), accessPolicy(), seo() == null ? null
						: new ArticleCommand.SeoCommand(seo().title(), seo().description(), seo().keywords(),
								seo().shareImageMediaId()));
	}
}
