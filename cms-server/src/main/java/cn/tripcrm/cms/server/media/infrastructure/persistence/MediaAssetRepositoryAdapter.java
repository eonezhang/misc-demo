package cn.tripcrm.cms.server.media.infrastructure.persistence;

import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetPage;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.media.domain.MediaFilter;
import cn.tripcrm.cms.server.media.domain.MediaType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class MediaAssetRepositoryAdapter implements MediaAssetRepository {

	private final MediaAssetJpaRepository delegate;
	private final MediaPersistenceMapper mapper;

	public MediaAssetRepositoryAdapter(MediaAssetJpaRepository delegate, MediaPersistenceMapper mapper) {
		this.delegate = delegate;
		this.mapper = mapper;
	}

	@Override
	public MediaAsset save(MediaAsset asset) {
		return mapper.toDomain(delegate.saveAndFlush(mapper.toEntity(asset)));
	}

	@Override
	public Optional<MediaAsset> findInSite(Long siteId, Long mediaId) {
		return delegate.findBySiteIdAndIdAndDeletedAtIsNull(siteId, mediaId).map(mapper::toDomain);
	}

	@Override
	public Map<Long, MediaAsset> findAllInSite(Long siteId, Collection<Long> mediaIds) {
		if (mediaIds == null || mediaIds.isEmpty()) {
			return Map.of();
		}
		List<Long> distinctIds = mediaIds.stream().filter(Objects::nonNull).distinct().toList();
		if (distinctIds.isEmpty()) {
			return Map.of();
		}
		return delegate.findBySiteIdAndIdInAndDeletedAtIsNull(siteId, distinctIds).stream()
				.map(mapper::toDomain)
				.collect(Collectors.toUnmodifiableMap(MediaAsset::id, Function.identity()));
	}

	@Override
	public boolean deleteIfUnreferenced(Long siteId, Long mediaId, Instant deletedAt) {
		// 与写路径净化后的占位形状一致（HtmlSanitizer 总以双引号重建属性）。0* 覆盖前导零：
		// 写/读路径都用 Long.parseLong 解析 \d+，因此 media://012 与 media://12 都指向同一份媒体。
		// 末尾引号保证 id 精确，不会把 media://12 误判成 media://123。
		String srcPattern = "src=\"media://0*" + mediaId + "\"";
		String posterPattern = "poster=\"media://0*" + mediaId + "\"";
		// LIKE 粗筛只取必要条件：任意前导零个数无法用单个 LIKE 表达，命中后仍由正则精确判定。
		String likePattern = "%media://%";
		return delegate.softDeleteIfUnreferenced(siteId, mediaId, deletedAt, srcPattern, posterPattern,
				likePattern) > 0;
	}

	@Override
	public MediaAssetPage findPage(Long siteId, MediaFilter filter, int page, int size) {
		Page<MediaAssetEntity> result = delegate.findAll(specification(siteId, filter),
				PageRequest.of(page, size, Sort.by(Sort.Order.desc("uploadedAt"), Sort.Order.desc("id"))));
		List<MediaAsset> items = result.getContent().stream().map(mapper::toDomain).toList();
		return new MediaAssetPage(items, result.getTotalElements());
	}

	/** 站点谓词永远在位：隔离由仓储层强制，不依赖调用方自觉。 */
	private Specification<MediaAssetEntity> specification(Long siteId, MediaFilter filter) {
		return (root, query, cb) -> {
			List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("siteId"), siteId));
			// 已删除/停用的媒体不进媒体库列表。
			predicates.add(cb.isNull(root.get("deletedAt")));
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
