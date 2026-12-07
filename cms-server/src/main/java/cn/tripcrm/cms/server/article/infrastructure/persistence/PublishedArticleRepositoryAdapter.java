package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.value.AccessPolicy;
import cn.tripcrm.cms.server.article.domain.value.PublicationState;
import cn.tripcrm.cms.server.article.domain.PublishedArticle;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleFilter;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleList;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSort;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSummary;
import cn.tripcrm.cms.server.article.domain.PublishedVersion;
import cn.tripcrm.cms.server.article.domain.value.PublishedVersionSnapshot;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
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
	private final NamedParameterJdbcTemplate jdbc;
	private final ArticlePersistenceMapper mapper;

	public PublishedArticleRepositoryAdapter(ArticleJpaRepository articles,
			PublishedVersionJpaRepository versions, NamedParameterJdbcTemplate jdbc,
			ArticlePersistenceMapper mapper) {
		this.articles = articles;
		this.versions = versions;
		this.jdbc = jdbc;
		this.mapper = mapper;
	}

	@Override
	public Optional<PublishedArticle> findCurrentByArticleId(Long siteId, Long articleId) {
		return articles.findBySiteIdAndIdAndDeletedAtIsNull(siteId, articleId)
				.map(mapper::toDomain)
				.filter(article -> article.publicationState() == PublicationState.PUBLISHED
						|| article.publicationState() == PublicationState.WITHDRAWN)
				.flatMap(article -> versions.findBySiteIdAndArticleIdAndSupersededAtIsNull(siteId, articleId)
						.map(version -> new PublishedArticle(article, mapper.toDomain(version))));
	}
	@Override
	public Optional<PublishedVersionSnapshot> findCurrentSnapshot(Long siteId, Long articleId) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("siteId", siteId)
				.addValue("articleId", articleId);
		List<Map<String, Object>> rows = jdbc.queryForList("""
				select pv.id as id, pv.column_id as frozen_column_id,
				       coalesce(pv.column_id, a.column_id) as column_id,
				       coalesce(r.version, 0) as source_revision_version
				  from published_version pv
				  join article a on a.id = pv.article_id and a.site_id = pv.site_id
				  left join article_revision r on r.id = pv.revision_id and r.site_id = pv.site_id
				 where pv.site_id = :siteId
				   and pv.article_id = :articleId
				   and pv.superseded_at is null
				""", params);
		if (rows.isEmpty()) {
			return Optional.empty();
		}
		Map<String, Object> row = rows.get(0);
		Long frozenColumnId = (Long) row.get("frozen_column_id");
		Long columnId = (Long) row.get("column_id");
		long sourceRevisionVersion = ((Number) row.get("source_revision_version")).longValue();
		long publishedVersionId = ((Number) row.get("id")).longValue();
		List<Long> tagIds = jdbc.queryForList("""
				select tag_id from published_version_tag
				 where site_id = :siteId and published_version_id = :publishedVersionId
				 order by tag_id
				""", new MapSqlParameterSource()
						.addValue("siteId", siteId)
						.addValue("publishedVersionId", publishedVersionId), Long.class);
		if (tagIds.isEmpty() && frozenColumnId == null) {
			// 发布时还没有标签镜像的旧线上版本：退回文章当前的标签关联，
			// 也就是前台/public 接口此刻仍然对外展示的那一份，避免空基准把所有草稿标签误报为新增。
			// 新发布路径总会写入 frozen_column_id，因此「上线时零标签」不会被误判成缺快照。
			tagIds = jdbc.queryForList("""
					select tag_id from article_tag
					 where site_id = :siteId and article_id = :articleId
					 order by tag_id
					""", params, Long.class);
		}
		return Optional.of(new PublishedVersionSnapshot(columnId, tagIds, sourceRevisionVersion));
	}

	@Override
	public Optional<PublishedArticle> findCurrentBySlug(Long siteId, String slug) {
		return articles.findBySiteIdAndSlugAndDeletedAtIsNull(siteId, slug)
				.map(mapper::toDomain)
				.filter(article -> article.publicationState() == PublicationState.PUBLISHED)
				.flatMap(article -> versions.findBySiteIdAndArticleIdAndSupersededAtIsNull(siteId, article.id())
						.map(version -> new PublishedArticle(article, mapper.toDomain(version))));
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
		versions.pruneHistoryTags(version.articleId());
		versions.pruneHistory(version.articleId());
		PublishedVersionEntity saved = versions.saveAndFlush(mapper.toEntity(version));
		// 冻结这一刻的结构属性：下一版编辑会改写 article 的栏目与标签，线上快照必须留住发布时的值。
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("publishedVersionId", saved.getId())
				.addValue("siteId", version.siteId())
				.addValue("articleId", version.articleId());
		jdbc.update("""
				update published_version pv
				   set column_id = a.column_id
				  from article a
				 where pv.id = :publishedVersionId
				   and a.id = pv.article_id and a.site_id = pv.site_id
				""", params);
		jdbc.update("""
				insert into published_version_tag(site_id, published_version_id, tag_id)
				select at.site_id, :publishedVersionId, at.tag_id
				  from article_tag at
				 where at.site_id = :siteId and at.article_id = :articleId
				""", params);
		return mapper.toDomain(saved);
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
