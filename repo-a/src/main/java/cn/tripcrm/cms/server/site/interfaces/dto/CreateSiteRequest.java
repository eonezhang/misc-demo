package cn.tripcrm.cms.server.site.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** 建站请求体：本期只认 siteCode 与名称，其余配置后补（工单 03）。 */
@Schema(description = "创建站点请求")
public record CreateSiteRequest(
		@Schema(description = "站点唯一标识码（由字母、数字、短横线组成）", example = "tech-blog", requiredMode = Schema.RequiredMode.REQUIRED)
		String siteCode,
		@Schema(description = "站点显示名称", example = "技术博客", requiredMode = Schema.RequiredMode.REQUIRED)
		String name) {
}
