package cn.tripcrm.cms.server.wechat.infrastructure.persistence;

import cn.tripcrm.cms.server.wechat.domain.WechatImport;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatImportRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class WechatImportRepositoryAdapter implements WechatImportRepository {

	private static final String COLUMNS = """
			id, site_id, source, source_id, dedupe_key, article_id, source_hash,
			requested_slug, column_id, tag_names, created_by, created_at
			""";

	private final JdbcTemplate jdbc;
	private final ObjectMapper json;
	private final RowMapper<WechatImport> mapper = (rs, row) -> new WechatImport(
			rs.getLong("id"),
			rs.getLong("site_id"),
			WechatRemoteSource.valueOf(rs.getString("source")),
			rs.getString("source_id"),
			rs.getString("dedupe_key"),
			nullableLong(rs, "article_id"),
			rs.getString("source_hash"),
			rs.getString("requested_slug"),
			nullableLong(rs, "column_id"),
			names(rs.getString("tag_names")),
			rs.getLong("created_by"),
			rs.getTimestamp("created_at").toInstant());

	public WechatImportRepositoryAdapter(JdbcTemplate jdbc, ObjectMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}

	@Override
	public Optional<WechatImport> findBySource(Long siteId, WechatRemoteSource source, String sourceId) {
		return jdbc.query("select " + COLUMNS + " from wechat_import "
						+ "where site_id = ? and source = ? and source_id = ?",
				mapper, siteId, source.name(), sourceId).stream().findFirst();
	}

	@Override
	public Optional<WechatImport> findByDedupeKey(String dedupeKey) {
		return jdbc.query("select " + COLUMNS + " from wechat_import where dedupe_key = ?",
				mapper, dedupeKey).stream().findFirst();
	}

	@Override
	public WechatImport save(WechatImport record) {
		return jdbc.query("""
				insert into wechat_import (
					site_id, source, source_id, dedupe_key, article_id, source_hash,
					requested_slug, column_id, tag_names, created_by, created_at
				) values (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?)
				on conflict (site_id, source, source_id) do update set
					article_id = excluded.article_id,
					source_hash = excluded.source_hash,
					requested_slug = excluded.requested_slug,
					column_id = excluded.column_id,
					tag_names = excluded.tag_names
				returning\n""" + COLUMNS,
				mapper,
				record.siteId(), record.source().name(), record.sourceId(), record.dedupeKey(),
				record.articleId(), record.sourceHash(), record.requestedSlug(), record.columnId(),
				jsonArray(record.tagNames()), record.createdBy(), Timestamp.from(record.createdAt()))
				.stream().findFirst().orElseThrow();
	}

	private String jsonArray(List<String> values) {
		try {
			return json.writeValueAsString(values);
		} catch (JacksonException failure) {
			throw new IllegalStateException("failed to serialize import tags", failure);
		}
	}

	private List<String> names(String raw) {
		if (raw == null || raw.isBlank()) {
			return List.of();
		}
		try {
			JsonNode node = json.readTree(raw);
			List<String> values = new ArrayList<>();
			if (node.isArray()) {
				for (JsonNode item : node) {
					values.add(item.asString());
				}
			}
			return List.copyOf(values);
		} catch (JacksonException failure) {
			return List.of();
		}
	}

	private static Long nullableLong(java.sql.ResultSet rs, String column) throws java.sql.SQLException {
		long value = rs.getLong(column);
		return rs.wasNull() ? null : value;
	}
}
