package cn.tripcrm.cms.server.infrastructure.persistence.article;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

import java.util.Optional;

public interface ArticleRevisionJpaRepository extends JpaRepository<ArticleRevisionEntity, Long> {

	Optional<ArticleRevisionEntity> findBySiteIdAndArticleId(Long siteId, Long articleId);

	/**
	 * 审核类迁移的乐观锁落点：版本仍是审阅人看到的那一版才更新审核字段，
	 * 否则影响 0 行，由适配器翻译成 409。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ArticleRevisionEntity item
			   set item.reviewState = :reviewState,
			       item.submittedAt = :submittedAt,
			       item.submittedBy = :submittedBy,
			       item.submissionNote = :submissionNote,
			       item.publishAt = :publishAt,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.articleId = :articleId
			   and item.version = :expectedVersion
			""")
	int transition(@Param("siteId") Long siteId, @Param("articleId") Long articleId,
			@Param("reviewState") String reviewState, @Param("submittedAt") Instant submittedAt,
			@Param("submittedBy") Long submittedBy, @Param("submissionNote") String submissionNote,
			@Param("publishAt") Instant publishAt,
			@Param("newVersion") long newVersion, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt, @Param("expectedVersion") long expectedVersion);

	/** 队列只列出未软删文章的那份 Revision；软删的文章不出现在任何列表里。 */
	@Query("""
			select item from ArticleRevisionEntity item
			 where item.siteId = :siteId
			   and item.reviewState = :reviewState
			   and exists (select 1 from ArticleEntity article
			                where article.id = item.articleId
			                  and article.siteId = :siteId
			                  and article.deletedAt is null)
			""")
	Page<ArticleRevisionEntity> findQueuePage(@Param("siteId") Long siteId,
			@Param("reviewState") String reviewState, Pageable pageable);
}
