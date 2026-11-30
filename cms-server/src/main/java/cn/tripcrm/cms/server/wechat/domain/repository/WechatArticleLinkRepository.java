package cn.tripcrm.cms.server.wechat.domain.repository;

import cn.tripcrm.cms.server.wechat.domain.WechatArticleLink;

import java.util.List;
import java.util.Optional;

/** 出站端口：文章与公众号外部身份的关联。 */
public interface WechatArticleLinkRepository {

	Optional<WechatArticleLink> findByArticle(Long siteId, long articleId);

	WechatArticleLink save(WechatArticleLink link);

	/** 待回查发布结果的文章，按上次检查时间从旧到新。 */
	List<WechatArticleLink> findPublishing(int limit);

	/**
	 * 只回填发布状态，条件是 publish_id 未变且仍处于 PUBLISHING；
	 * 与人工同步/删除并发时不会覆盖更新的本地状态。
	 */
	void savePublicationCheck(WechatArticleLink link);
}
