package cn.tripcrm.cms.server.infrastructure.persistence.article;

import cn.tripcrm.cms.server.domain.article.ReviewRecord;
import cn.tripcrm.cms.server.domain.article.ReviewRecordRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ReviewRecordRepositoryAdapter implements ReviewRecordRepository {

	private final ReviewRecordJpaRepository records;

	public ReviewRecordRepositoryAdapter(ReviewRecordJpaRepository records) {
		this.records = records;
	}

	@Override
	public ReviewRecord append(ReviewRecord record) {
		return records.saveAndFlush(ReviewRecordEntity.from(record)).toDomain();
	}

	@Override
	public List<ReviewRecord> findForArticle(Long siteId, Long articleId) {
		return records.findBySiteIdAndArticleIdOrderByReviewedAtDescIdDesc(siteId, articleId).stream()
				.map(ReviewRecordEntity::toDomain)
				.toList();
	}
}
