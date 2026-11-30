package cn.tripcrm.cms.server.wechat.domain.repository;

import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;
import cn.tripcrm.cms.server.wechat.domain.WechatImport;

import java.util.Optional;

/** 出站端口：导入意图与去重记录的持久化。 */
public interface WechatImportRepository {

	Optional<WechatImport> findBySource(Long siteId, WechatRemoteSource source, String sourceId);

	Optional<WechatImport> findByDedupeKey(String dedupeKey);

	WechatImport save(WechatImport record);
}
