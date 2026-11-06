package cn.tripcrm.cms.server.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ArticleRevisionJpaRepository extends JpaRepository<ArticleRevisionEntity, Long> {

	Optional<ArticleRevisionEntity> findBySiteIdAndArticleId(Long siteId, Long articleId);
}
