package cn.tripcrm.cms.server.site.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SiteRepositoryAdapter implements SiteRepository {

	/** 与 V2__create_site.sql 的约束名一致；只有它才代表 siteCode 重复。 */
	private static final String SITE_CODE_UNIQUE_CONSTRAINT = "uq_site_site_code";

	private final SiteJpaRepository delegate;
	private final SitePersistenceMapper mapper;

	public SiteRepositoryAdapter(SiteJpaRepository delegate, SitePersistenceMapper mapper) {
		this.delegate = delegate;
		this.mapper = mapper;
	}

	@Override
	public Optional<Site> findByCode(String siteCode) {
		return delegate.findBySiteCode(siteCode).map(mapper::toDomain);
	}

	@Override
	public List<Site> findAllByIds(List<Long> ids) {
		return delegate.findAllById(ids).stream().map(mapper::toDomain).toList();
	}

	@Override
	public List<Site> findAll() {
		return delegate.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
				.map(mapper::toDomain).toList();
	}

	/**
	 * 唯一性只由库的唯一约束裁定：并发下后插入者会拿到约束冲突，在这里翻译成领域冲突，
	 * 由上层统一回 409，而不是泄漏成 500。saveAndFlush 让约束在事务提交前、即在这里就触发。
	 * 只翻译 site_code 唯一约束的冲突；其它完整性错误（字段超长、未来的 NOT NULL/check）
	 * 原样上抛，绝不误报成"站点已存在"。
	 */
	@Override
	public Site save(Site site) {
		try {
			return mapper.toDomain(delegate.saveAndFlush(mapper.toEntity(site)));
		} catch (DataIntegrityViolationException violation) {
			if (site.id() == null && isSiteCodeConflict(violation)) {
				throw new BusinessException(SiteErrorCode.SITE_CODE_CONFLICT);
			}
			throw violation;
		}
	}

	private static boolean isSiteCodeConflict(DataIntegrityViolationException violation) {
		for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains(SITE_CODE_UNIQUE_CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}
}
