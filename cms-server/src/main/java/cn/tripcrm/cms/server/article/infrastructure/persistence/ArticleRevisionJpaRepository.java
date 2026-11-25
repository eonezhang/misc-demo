package cn.tripcrm.cms.server.article.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

import java.util.Optional;

public interface ArticleRevisionJpaRepository extends JpaRepository<ArticleRevisionEntity, Long> {

	Optional<ArticleRevisionEntity> findBySiteIdAndArticleIdAndActiveTrue(Long siteId, Long articleId);

	/**
	 * 已上线后活动引用会被清除（线上版本冻结、审核 Revision 转为历史），此时读最近一份 Revision，
	 * 让已上线文章仍然可读、可开始下一版编辑。
	 */
	Optional<ArticleRevisionEntity> findFirstBySiteIdAndArticleIdOrderByIdDesc(Long siteId, Long articleId);

	/**
	 * 审核类迁移的乐观锁落点：版本仍是审阅人看到的那一版才更新审核字段，
	 * 否则影响 0 行，由适配器翻译成 409。
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update ArticleRevisionEntity item
			   set item.reviewState = :reviewState,
			       item.submittedAt = :submittedAt,
			       item.active = :active,
			       item.submittedBy = :submittedBy,
			       item.submissionNote = :submissionNote,
			       item.publishAt = :publishAt,
			       item.version = :newVersion,
			       item.updatedBy = :updatedBy,
			       item.updatedAt = :updatedAt
			 where item.siteId = :siteId
			   and item.articleId = :articleId
			   and item.id = :revisionId
			   and item.version = :expectedVersion
			""")
	int transition(@Param("siteId") Long siteId, @Param("articleId") Long articleId,
			@Param("revisionId") Long revisionId,
			@Param("reviewState") String reviewState, @Param("submittedAt") Instant submittedAt, @Param("active") boolean active,
			@Param("submittedBy") Long submittedBy, @Param("submissionNote") String submissionNote,
			@Param("publishAt") Instant publishAt,
			@Param("newVersion") long newVersion, @Param("updatedBy") long updatedBy,
			@Param("updatedAt") Instant updatedAt, @Param("expectedVersion") long expectedVersion);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update ArticleRevisionEntity item set item.active = false where item.siteId = :siteId and item.articleId = :articleId and item.active = true")
	int deactivateActive(@Param("siteId") Long siteId, @Param("articleId") Long articleId);


	@Query("""
			select item from ArticleRevisionEntity item
			 where item.siteId = :siteId
			   and item.reviewState = :reviewState
			   and item.id = (select max(latest.id) from ArticleRevisionEntity latest
			                   where latest.siteId = :siteId
			                     and latest.articleId = item.articleId
			                     and latest.reviewState = :reviewState)
			   and exists (select 1 from ArticleEntity article
			                where article.id = item.articleId
			                  and article.siteId = :siteId
			                  and article.deletedAt is null)
			""")
	Page<ArticleRevisionEntity> findQueuePage(@Param("siteId") Long siteId,
			@Param("reviewState") String reviewState, Pageable pageable);
}
