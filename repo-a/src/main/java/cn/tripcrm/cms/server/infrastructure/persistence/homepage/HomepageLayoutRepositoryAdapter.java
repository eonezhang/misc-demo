package cn.tripcrm.cms.server.infrastructure.persistence.homepage;

import cn.tripcrm.cms.server.domain.homepage.HomepageLayout;
import cn.tripcrm.cms.server.domain.homepage.HomepageLayoutRepository;
import cn.tripcrm.cms.server.domain.homepage.HomepageLayoutVersionConflictException;
import cn.tripcrm.cms.server.domain.homepage.HomepageModule;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class HomepageLayoutRepositoryAdapter implements HomepageLayoutRepository {

	/** 与 V13 的约束名一致；只有它代表"同一站点被并发首次写入"。 */
	private static final String SITE_UNIQUE_CONSTRAINT = "uq_homepage_layout_site";

	private final HomepageLayoutJpaRepository layouts;
	private final HomepageLayoutChangeJpaRepository changes;
	private final HomepageLayoutCodec codec;

	public HomepageLayoutRepositoryAdapter(HomepageLayoutJpaRepository layouts,
			HomepageLayoutChangeJpaRepository changes, HomepageLayoutCodec codec) {
		this.layouts = layouts;
		this.changes = changes;
		this.codec = codec;
	}

	@Override
	public Optional<HomepageLayout> findBySite(Long siteId) {
		return layouts.findBySiteId(siteId).map(entity -> entity.toDomain(codec));
	}

	@Override
	public HomepageLayout insert(HomepageLayout layout) {
		try {
			return layouts.saveAndFlush(HomepageLayoutEntity.from(layout, codec)).toDomain(codec);
		} catch (DataIntegrityViolationException violation) {
			if (isSiteConflict(violation)) {
				throw conflict(layout.siteId(), 0);
			}
			throw violation;
		}
	}

	@Override
	public HomepageLayout revise(HomepageLayout layout, long expectedVersion) {
		int updated = layouts.revise(layout.siteId(), codec.encode(layout.modules()), layout.version(),
				layout.updatedBy(), layout.updatedAt(), expectedVersion);
		if (updated == 0) {
			throw conflict(layout.siteId(), expectedVersion);
		}
		return layout;
	}

	@Override
	public void appendChange(Long siteId, List<HomepageModule> before, List<HomepageModule> after,
			long actorId, Instant changedAt) {
		changes.saveAndFlush(HomepageLayoutChangeEntity.of(siteId,
				before == null ? null : codec.encode(before), codec.encode(after), actorId, changedAt));
	}

	private HomepageLayoutVersionConflictException conflict(Long siteId, long expectedVersion) {
		return layouts.findBySiteId(siteId)
				.map(current -> new HomepageLayoutVersionConflictException(expectedVersion,
						current.version(), current.updatedBy()))
				.orElseGet(() -> new HomepageLayoutVersionConflictException(expectedVersion, 0, null));
	}

	private static boolean isSiteConflict(DataIntegrityViolationException violation) {
		for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains(SITE_UNIQUE_CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}
}
