package cn.tripcrm.cms.server.wechat.domain.port;

import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.value.WechatDraft;
import cn.tripcrm.cms.server.wechat.domain.value.WechatPublicationResult;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteArticle;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemotePage;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;

import java.time.Instant;

/** 出站端口：公众号 HTTP API。实现层负责 token、multipart 与错误码翻译。 */
public interface WechatGateway {

	String accessToken(WechatCredential credential);

	String uploadContentImage(String accessToken, byte[] bytes, String contentType);

	String uploadCoverMaterial(String accessToken, byte[] bytes, String contentType);

	String createDraft(String accessToken, WechatDraft draft);

	void updateDraft(String accessToken, String mediaId, WechatDraft draft);

	/** 草稿列表里的 update_time；找不到时返回 null（草稿可能已被删除或超出扫描上限）。 */
	Instant draftUpdatedAt(String accessToken, String mediaId);

	void deleteDraft(String accessToken, String mediaId);

	String submitPublication(String accessToken, String mediaId);

	WechatPublicationResult publicationStatus(String accessToken, String publishId);

	/** 拉取本账号的草稿箱或发布列表；只读，不修改公众号内容。 */
	WechatRemotePage listRemote(String accessToken, WechatRemoteSource source, int offset, int count);

	/** 读取一篇远程文章的完整正文；PUBLISHED 来源按 article_id 在发布列表中查找。 */
	WechatRemoteArticle getRemoteArticle(String accessToken, WechatRemoteSource source, String sourceId);

	/** 下载微信图床图片字节，用于导入时本地化媒体。 */
	byte[] downloadImage(String url);
}
