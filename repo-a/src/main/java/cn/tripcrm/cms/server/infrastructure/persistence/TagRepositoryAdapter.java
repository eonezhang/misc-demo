package cn.tripcrm.cms.server.infrastructure.persistence;

import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagNormalizedNameConflictException;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import cn.tripcrm.cms.server.domain.tag.TagVersionConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class TagRepositoryAdapter implements TagRepository {

	/** 与 V7__create_site_tag.sql 的约束名一致；只有它才代表站点内归一化名称重复（改名撞名）。 */
	private static final String NORMALIZED_NAME_UNIQUE_CONSTRAINT = "uq_site_tag_normalized_name";

	private final TagJpaRepository delegate;

	public TagRepositoryAdapter(TagJpaRepository delegate) {
		this.delegate = delegate;
	}

	@Override
	public Optional<Tag> findInSite(Long siteId, Long tagId) {
		return delegate.findBySiteIdAndId(siteId, tagId).map(TagEntity::toDomain);
	}

	@Override
	public Optional<Tag> findByNormalizedName(Long siteId, String normalizedName) {
		return delegate.findBySiteIdAndNormalizedName(siteId, normalizedName).map(TagEntity::toDomain);
	}

	@Override
	public List<Tag> findAllBySite(Long siteId) {
		return delegate.findAllBySiteIdOrderByIdAsc(siteId).stream().map(TagEntity::toDomain).toList();
	}

	@Override
	public int insertIfAbsent(Tag tag) {
		return delegate.insertIfAbsent(tag.siteId(), tag.name(), tag.normalizedName(), tag.enabled(),
				tag.version(), tag.updatedBy(), tag.updatedAt());
	}

	@Override
	public void revise(Tag revised, long expectedVersion) {
		try {
			int updated = delegate.revise(revised.siteId(), revised.id(), revised.name(),
					revised.normalizedName(), revised.enabled(), revised.version(), revised.updatedBy(),
					revised.updatedAt(), expectedVersion);
			if (updated == 0) {
				throw conflict(revised.siteId(), revised.id(), expectedVersion);
			}
		} catch (DataIntegrityViolationException violation) {
			// 条件更新过了版本关，却在唯一约束上落败：并发把名字改成了另一个标签已有的归一化名。
			if (isNormalizedNameConflict(violation)) {
				throw new TagNormalizedNameConflictException(revised.normalizedName());
			}
			throw violation;
		}
	}

	@Override
	public long referenceCount(Long siteId, Long tagId) {
		return delegate.referenceCount(siteId, tagId);
	}

	@Override
	public Map<Long, Integer> referenceCounts(Long siteId) {
		Map<Long, Integer> counts = new HashMap<>();
		for (Object[] row : delegate.referenceCounts(siteId)) {
			counts.put(((Number) row[0]).longValue(), ((Number) row[1]).intValue());
		}
		return counts;
	}

	@Override
	public void transferReferences(Long siteId, Long sourceTagId, Long targetTagId) {
		delegate.insertTransferredReferences(siteId, sourceTagId, targetTagId);
		delegate.deleteSourceReferences(siteId, sourceTagId);
	}

	@Override
	public boolean deleteIfUnreferenced(Long siteId, Long tagId) {
		return delegate.deleteIfUnreferenced(siteId, tagId) > 0;
	}

	@Override
	public List<Tag> findArticleTags(Long siteId, Long articleId) {
		return delegate.findArticleTags(siteId, articleId).stream().map(TagEntity::toDomain).toList();
	}

	@Override
	public void replaceArticleTags(Long siteId, Long articleId, List<Long> tagIds) {
		delegate.deleteArticleTags(siteId, articleId);
		for (Long tagId : tagIds) {
			delegate.insertArticleTag(siteId, articleId, tagId);
		}
	}

	private TagVersionConflictException conflict(Long siteId, Long tagId, long expectedVersion) {
		return delegate.findBySiteIdAndId(siteId, tagId)
				.map(current -> new TagVersionConflictException(expectedVersion, current.version(),
						current.updatedBy()))
				.orElseGet(() -> new TagVersionConflictException(expectedVersion, 0, null));
	}

	private static boolean isNormalizedNameConflict(DataIntegrityViolationException violation) {
		for (Throwable cause = violation; cause != null; cause = cause.getCause()) {
			String message = cause.getMessage();
			if (message != null && message.contains(NORMALIZED_NAME_UNIQUE_CONSTRAINT)) {
				return true;
			}
		}
		return false;
	}
}
