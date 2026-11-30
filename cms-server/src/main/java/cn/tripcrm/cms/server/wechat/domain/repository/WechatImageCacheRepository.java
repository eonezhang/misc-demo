package cn.tripcrm.cms.server.wechat.domain.repository;

import java.util.Optional;

/** 出站端口：媒体到微信图床地址的缓存，避免同一张图重复上传消耗素材配额。 */
public interface WechatImageCacheRepository {

	Optional<String> findUrl(Long siteId, long mediaId, String contentHash);

	void remember(Long siteId, long mediaId, String contentHash, String remoteUrl);
}
