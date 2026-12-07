package cn.tripcrm.cms.server.article.domain.repository;

import cn.tripcrm.cms.server.article.domain.ReviewRecord;
import java.util.List;

/** 出站端口：审核留痕。只提供追加与读取，没有更新与删除。 */
public interface ReviewRecordRepository {

	ReviewRecord append(ReviewRecord record);

	/** 某篇文章的全部留痕，最新在前；站点谓词由适配器强制。 */
	List<ReviewRecord> findForArticle(Long siteId, Long articleId);
}
