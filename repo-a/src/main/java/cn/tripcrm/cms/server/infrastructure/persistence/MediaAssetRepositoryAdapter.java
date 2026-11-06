package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.media.MediaAsset;
import cn.tripcrm.cms.server.domain.media.MediaAssetPage;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.media.MediaFilter;
import cn.tripcrm.cms.server.domain.media.MediaType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
public class MediaAssetRepositoryAdapter implements MediaAssetRepository {

	private final MediaAssetJpaRepository delegate;

	public MediaAssetRepositoryAdapter(MediaAssetJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public MediaAsset save(MediaAsset asset) {
		return delegate.saveAndFlush(MediaAssetEntity.from(asset)).toDomain();
	}

	@Override
	public Optional<MediaAsset> findInSite(Long siteId, Long mediaId) {
		return delegate.findBySiteIdAndId(siteId, mediaId).map(MediaAssetEntity::toDomain);
	}

	@Override
	public MediaAssetPage findPage(Long siteId, MediaFilter filter, int page, int size) {
		Page<MediaAssetEntity> result = delegate.findAll(specification(siteId, filter),
				PageRequest.of(page, size, Sort.by(Sort.Order.desc("uploadedAt"), Sort.Order.desc("id"))));
		List<MediaAsset> items = result.getContent().stream().map(MediaAssetEntity::toDomain).toList();
		return new MediaAssetPage(items, result.getTotalElements());
	}

	/** 站点谓词永远在位：隔离由仓储层强制，不依赖调用方自觉。 */
	private Specification<MediaAssetEntity> specification(Long siteId, MediaFilter filter) {
		return (root, query, cb) -> {
			List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("siteId"), siteId));
			if (!filter.types().isEmpty()) {
				predicates.add(root.get("type").in(filter.types().stream().map(MediaType::name).toList()));
			}
			if (filter.filenameContains() != null) {
				String pattern = "%" + escapeLike(filter.filenameContains().toLowerCase(Locale.ROOT)) + "%";
				predicates.add(cb.like(cb.lower(root.<String>get("originalFilename")), pattern, '\\'));
			}
			if (filter.uploaderId() != null) {
				predicates.add(cb.equal(root.get("uploaderId"), filter.uploaderId()));
			}
			if (filter.createdFrom() != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("uploadedAt"), filter.createdFrom()));
			}
			if (filter.createdTo() != null) {
				predicates.add(cb.lessThanOrEqualTo(root.<Instant>get("uploadedAt"), filter.createdTo()));
			}
			return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
		};
	}

	private static String escapeLike(String raw) {
		return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
