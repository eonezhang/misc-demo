package cn.tripcrm.cms.server.infrastructure.persistence.article;

import cn.tripcrm.cms.server.domain.article.AccessPolicy;
import cn.tripcrm.cms.server.domain.article.PublicationState;
import cn.tripcrm.cms.server.domain.article.PublishedArticle;
import cn.tripcrm.cms.server.domain.article.PublishedArticleFilter;
import cn.tripcrm.cms.server.domain.article.PublishedArticleList;
import cn.tripcrm.cms.server.domain.article.PublishedArticleRepository;
import cn.tripcrm.cms.server.domain.article.PublishedArticleSort;
import cn.tripcrm.cms.server.domain.article.PublishedArticleSummary;
import cn.tripcrm.cms.server.domain.article.PublishedVersion;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 线上版本的读写：当前生效版本每篇文章至多一份，发布时把原当前版本降为历史并只保留一份历史快照。
 * 前台按 slug 定位，且必须同时满足"线上状态为已上线"与"文章未软删"。
 */
@Repository
public class PublishedArticleRepositoryAdapter implements PublishedArticleRepository {

	/**
	 * 列表只读模型：已上线（publication_state = PUBLISHED）且未软删的文章，
	 * 与当前生效的那份线上版本（superseded_at 为空）连接。条件为空的参数用 cast 固定类型，
	 * 避免 PostgreSQL 在“参数 is null”时无法推断参数类型。
	 */
	private static final String FROM_WHERE = """
			from article a
			join published_version pv on pv.article_id = a.id and pv.superseded_at is null
			left join site_column c on c.id = a.column_id and c.site_id = a.site_id
			where a.site_id = :siteId
			  and a.publication_state = 'PUBLISHED'
			  and a.deleted_at is null
			  and (:filterColumns = false or a.column_id in (:columnIds))
			  and (cast(:tagId as bigint) is null
			       or exists (select 1 from article_tag ref
			                   where ref.site_id = a.site_id
			                     and ref.article_id = a.id
			                     and ref.tag_id = cast(:tagId as bigint)))
			  and (cast(:titleFragment as text) is null
			       or position(lower(cast(:titleFragment as text)) in lower(pv.title)) > 0)
			""";

	private static final String SUMMARY_COLUMNS = """
			select a.id as article_id, a.slug as slug, pv.title as title, pv.summary as summary,
			       c.column_code as column_code, a.published_at as published_at,
			       a.view_count as view_count, pv.access_policy as access_policy,
			       pv.cover_media_id as cover_media_id
			""";

	private static final RowMapper<PublishedArticleSummary> SUMMARY_MAPPER =
			(rs, rowNum) -> new PublishedArticleSummary(rs.getLong("article_id"), rs.getString("slug"),
					rs.getString("title"), rs.getString("summary"), rs.getString("column_code"),
					rs.getObject("published_at", OffsetDateTime.class).toInstant(),
					rs.getLong("view_count"), AccessPolicy.valueOf(rs.getString("access_policy")),
					rs.getObject("cover_media_id", Long.class));

	private final ArticleJpaRepository articles;
	private final PublishedVersionJpaRepository versions;
	private final SeoKeywordsCodec codec;
	private final NamedParameterJdbcTemplate jdbc;

	public PublishedArticleRepositoryAdapter(ArticleJpaRepository articles,
			PublishedVersionJpaRepository versions, SeoKeywordsCodec codec, NamedParameterJdbcTemplate jdbc) {
		this.articles = articles;
		this.versions = versions;
		this.codec = codec;
		this.jdbc = jdbc;
	}

	@Override
	public Optional<PublishedArticle> findCurrentBySlug(Long siteId, String slug) {
		return articles.findBySiteIdAndSlugAndDeletedAtIsNull(siteId, slug)
				.map(ArticleEntity::toDomain)
				.filter(article -> article.publicationState() == PublicationState.PUBLISHED)
				.flatMap(article -> versions
						.findBySiteIdAndArticleIdAndSupersededAtIsNull(siteId, article.id())
						.map(version -> new PublishedArticle(article, version.toDomain(codec))));
	}

	@Override
	public PublishedArticleList findPublished(Long siteId, PublishedArticleFilter filter) {
		MapSqlParameterSource params = filterParameters(siteId, filter);
		Long total = jdbc.queryForObject("select count(*) " + FROM_WHERE, params, Long.class);
		List<PublishedArticleSummary> items = jdbc.query(
				SUMMARY_COLUMNS + FROM_WHERE + orderBy(filter.sort())
						+ " limit :limit offset :offset",
				params, SUMMARY_MAPPER);
		return new PublishedArticleList(items, total == null ? 0 : total);
	}

	@Override
	public List<PublishedArticleSummary> findPublishedByIds(Long siteId, List<Long> articleIds) {
		if (articleIds.isEmpty()) {
			return List.of();
		}
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("siteId", siteId)
				.addValue("ids", articleIds)
				.addValue("filterColumns", false)
				.addValue("columnIds", List.of(-1L))
				.addValue("tagId", null)
				.addValue("titleFragment", null);
		return jdbc.query(SUMMARY_COLUMNS + FROM_WHERE + " and a.id in (:ids)", params, SUMMARY_MAPPER);
	}

	@Override
	public PublishedVersion publish(PublishedVersion version) {
		versions.supersede(version.articleId(), version.publishedAt());
		versions.pruneHistory(version.articleId());
		return versions.saveAndFlush(PublishedVersionEntity.from(version, codec)).toDomain(codec);
	}

	private static MapSqlParameterSource filterParameters(Long siteId, PublishedArticleFilter filter) {
		return new MapSqlParameterSource()
				.addValue("siteId", siteId)
				.addValue("filterColumns", !filter.columnIds().isEmpty())
				.addValue("columnIds", filter.columnIds().isEmpty() ? List.of(-1L) : filter.columnIds())
				.addValue("tagId", filter.tagId())
				.addValue("titleFragment", filter.titleFragment())
				.addValue("limit", filter.limit())
				.addValue("offset", filter.offset());
	}

	/** 排序方向由枚举决定，字符串永远不来自请求参数，因此没有拼接注入面。 */
	private static String orderBy(PublishedArticleSort sort) {
		return switch (sort) {
			case PUBLISHED_AT_ASC -> " order by a.published_at asc, a.id asc";
			case PUBLISHED_AT_DESC -> " order by a.published_at desc, a.id desc";
			case VIEWS_ASC -> " order by a.view_count asc, a.id asc";
			case VIEWS_DESC -> " order by a.view_count desc, a.id desc";
		};
	}
}
