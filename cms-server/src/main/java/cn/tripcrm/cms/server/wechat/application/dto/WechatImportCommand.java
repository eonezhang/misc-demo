package cn.tripcrm.cms.server.wechat.application.dto;

import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;

import java.util.List;

/** 一次导入的入参；slug 为空时由系统生成 wx-<hash>，标签为空表示不自动打标签。 */
public record WechatImportCommand(WechatRemoteSource source, String sourceId, String slug, Long columnId,
		List<String> tagNames) {
}
