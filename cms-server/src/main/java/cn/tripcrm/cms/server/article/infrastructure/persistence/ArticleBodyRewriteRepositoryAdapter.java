package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.repository.ArticleBodyRewriteRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 全库重渲染的 JDBC 适配器：只按 id 游标分批读写两处正文字段，绕开 JPA 的版本与脏检查。
 * 写回条件带上读取时的 Markdown，避免覆盖并发编辑保存的新正文。
 */
@Repository
public class ArticleBodyRewriteRepositoryAdapter implements ArticleBodyRewriteRepository {

	private static final String REVISION_BATCH = """
			select id, body_markdown, body_html
			  from article_revision
			 where id > ?
			 order by id
			 limit ?
			""";

	private static final String PUBLISHED_VERSION_BATCH = """
			select id, body_markdown, body_html
			  from published_version
			 where id > ?
			 order by id
			 limit ?
			""";

	private final JdbcTemplate jdbc;

	public ArticleBodyRewriteRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<StoredBody> revisionsAfter(long afterId, int limit) {
		return jdbc.query(REVISION_BATCH,
				(rs, rowNum) -> new StoredBody(rs.getLong("id"), rs.getString("body_markdown"),
						rs.getString("body_html")),
				afterId, limit);
	}

	@Override
	public List<StoredBody> publishedVersionsAfter(long afterId, int limit) {
		return jdbc.query(PUBLISHED_VERSION_BATCH,
				(rs, rowNum) -> new StoredBody(rs.getLong("id"), rs.getString("body_markdown"),
						rs.getString("body_html")),
				afterId, limit);
	}

	@Override
	public boolean updateRevisionHtml(long id, String markdown, String html) {
		return jdbc.update("update article_revision set body_html = ?"
				+ " where id = ? and body_markdown = ?", html, id, markdown) > 0;
	}

	@Override
	public boolean updatePublishedVersionHtml(long id, String markdown, String html) {
		return jdbc.update("update published_version set body_html = ?"
				+ " where id = ? and body_markdown = ?", html, id, markdown) > 0;
	}
}
