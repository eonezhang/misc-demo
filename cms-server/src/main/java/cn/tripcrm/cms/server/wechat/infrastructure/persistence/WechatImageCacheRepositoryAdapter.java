package cn.tripcrm.cms.server.wechat.infrastructure.persistence;

import cn.tripcrm.cms.server.wechat.domain.repository.WechatImageCacheRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Repository
public class WechatImageCacheRepositoryAdapter implements WechatImageCacheRepository {

	private final JdbcTemplate jdbc;

	public WechatImageCacheRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<String> findUrl(Long siteId, long mediaId, String contentHash) {
		return jdbc.query("""
				select remote_value from wechat_image_cache
				 where site_id = ? and media_asset_id = ? and content_hash = ?
				""", (rs, row) -> rs.getString(1), siteId, mediaId, contentHash)
				.stream().findFirst();
	}

	@Override
	public void remember(Long siteId, long mediaId, String contentHash, String remoteUrl) {
		jdbc.update("""
				insert into wechat_image_cache (site_id, media_asset_id, content_hash, remote_value, created_at)
				values (?, ?, ?, ?, ?)
				on conflict (site_id, media_asset_id, content_hash) do nothing
				""", siteId, mediaId, contentHash, remoteUrl, Timestamp.from(Instant.now()));
	}
}
