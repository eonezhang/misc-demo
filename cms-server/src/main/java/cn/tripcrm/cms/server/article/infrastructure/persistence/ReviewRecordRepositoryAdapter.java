package cn.tripcrm.cms.server.article.infrastructure.persistence;

import cn.tripcrm.cms.server.article.domain.ReviewRecord;
import cn.tripcrm.cms.server.article.domain.repository.ReviewRecordRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ReviewRecordRepositoryAdapter implements ReviewRecordRepository {

	private final ReviewRecordJpaRepository records;
	private final ArticlePersistenceMapper mapper;

	public ReviewRecordRepositoryAdapter(ReviewRecordJpaRepository records, ArticlePersistenceMapper mapper) {
		this.records = records;
		this.mapper = mapper;
	}

	@Override
	public ReviewRecord append(ReviewRecord record) {
		return mapper.toDomain(records.saveAndFlush(mapper.toEntity(record)));
	}

	@Override
	public List<ReviewRecord> findForArticle(Long siteId, Long articleId) {
		return records.findBySiteIdAndArticleIdOrderByReviewedAtDescIdDesc(siteId, articleId).stream()
				.map(mapper::toDomain)
				.toList();
	}
}
