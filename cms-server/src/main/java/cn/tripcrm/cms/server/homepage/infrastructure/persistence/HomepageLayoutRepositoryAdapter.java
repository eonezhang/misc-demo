package cn.tripcrm.cms.server.homepage.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.homepage.domain.HomepageErrorCode;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayout;
import cn.tripcrm.cms.server.homepage.domain.HomepageLayoutRepository;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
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
	private final HomepageLayoutPersistenceMapper mapper;

	public HomepageLayoutRepositoryAdapter(HomepageLayoutJpaRepository layouts,
			HomepageLayoutChangeJpaRepository changes, HomepageLayoutCodec codec,
			HomepageLayoutPersistenceMapper mapper) {
		this.layouts = layouts;
		this.changes = changes;
		this.codec = codec;
		this.mapper = mapper;
	}

	@Override
	public Optional<HomepageLayout> findBySite(Long siteId) {
		return layouts.findBySiteId(siteId).map(mapper::toDomain);
	}

	@Override
	public HomepageLayout insert(HomepageLayout layout) {
		try {
			return mapper.toDomain(layouts.saveAndFlush(mapper.toEntity(layout)));
		} catch (DataIntegrityViolationException violation) {
			if (isSiteConflict(violation)) {
				throw conflict(layout.siteId());
			}
			throw violation;
		}
	}

	@Override
	public HomepageLayout revise(HomepageLayout layout, long expectedVersion) {
		int updated = layouts.revise(layout.siteId(), codec.encode(layout.modules()), layout.version(),
				layout.updatedBy(), layout.updatedAt(), expectedVersion);
		if (updated == 0) {
			throw conflict(layout.siteId());
		}
		return layout;
	}

	@Override
	public void appendChange(Long siteId, List<HomepageModule> before, List<HomepageModule> after,
			long actorId, Instant changedAt) {
		changes.saveAndFlush(HomepageLayoutChangeEntity.of(siteId,
				before == null ? null : codec.encode(before), codec.encode(after), actorId, changedAt));
	}

	private BusinessException conflict(Long siteId) {
		return layouts.findBySiteId(siteId)
				.map(current -> new BusinessException(HomepageErrorCode.HOMEPAGE_VERSION_CONFLICT,
						current.getVersion(), current.getUpdatedBy()))
				.orElseGet(() -> new BusinessException(HomepageErrorCode.HOMEPAGE_VERSION_CONFLICT, 0L, null));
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
