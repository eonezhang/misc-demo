package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteAlreadyExistsException;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SiteRepositoryAdapter implements SiteRepository {

	private final SiteJpaRepository delegate;

	public SiteRepositoryAdapter(SiteJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public Optional<Site> findByCode(String siteCode) {
		return delegate.findBySiteCode(siteCode).map(SiteEntity::toDomain);
	}

	@Override
	public List<Site> findAll() {
		return delegate.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
				.map(SiteEntity::toDomain).toList();
	}

	/**
	 * 唯一性只由库的唯一约束裁定：并发下后插入者会拿到约束冲突，在这里翻译成领域冲突，
	 * 由上层统一回 409，而不是泄漏成 500。这条路径也是顺序重复建站所走的路径。
	 */
	@Override
	public Site save(Site site) {
		try {
			return delegate.saveAndFlush(SiteEntity.from(site)).toDomain();
		} catch (DataIntegrityViolationException conflict) {
			throw new SiteAlreadyExistsException(site.siteCode());
		}
	}
}
