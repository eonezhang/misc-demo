package cn.tripcrm.cms.server.infrastructure.persistence.article;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRecordJpaRepository extends JpaRepository<ReviewRecordEntity, Long> {

	List<ReviewRecordEntity> findBySiteIdAndArticleIdOrderByReviewedAtDescIdDesc(Long siteId, Long articleId);
}
