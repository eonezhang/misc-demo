package cn.tripcrm.cms.server.homepage.interfaces.dto;

import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.homepage.interfaces.validation.ValidHomepageModule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** 整版保存首页版式的请求体，负责 DTO 结构与类型白名单校验。 */
@Schema(description = "更新首页版式请求")
public record UpdateHomepageLayoutRequest(
		@Schema(description = "期望的当前版本号（首次编排传 0）", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.EXPECTED_VERSION_REQUIRED}")
		Long expectedVersion,
		@Schema(description = "有序首页模块列表", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "{validation.MODULES_REQUIRED}")
		@Valid
		List<ModuleRequest> modules) {

	@ValidHomepageModule
	@Schema(description = "首页模块定义")
	public record ModuleRequest(
			@Schema(description = "模块类型（LATEST / COLUMN / FEATURED）", example = "LATEST", requiredMode = Schema.RequiredMode.REQUIRED)
			@NotBlank(message = "{validation.MODULE_TYPE_REQUIRED}")
			@OneOf(values = {"LATEST", "COLUMN", "FEATURED"}, message = "{validation.MODULE_TYPE_NOT_SUPPORTED}")
			String type,
			@Schema(description = "显示文章数量（1-20，LATEST 与 COLUMN 必填）", example = "5")
			@Min(value = HomepageModule.MIN_SIZE, message = "{validation.SIZE_OUT_OF_RANGE}")
			@Max(value = HomepageModule.MAX_SIZE, message = "{validation.SIZE_OUT_OF_RANGE}")
			Integer size,
			@Schema(description = "栏目编码（COLUMN 必填，LATEST 可选）", example = "news")
			String columnCode,
			@Schema(description = "是否包含子栏目（COLUMN 可选）", example = "true")
			Boolean includeChildren,
			@Schema(description = "精选文章列表（FEATURED 必填，1-20 篇）")
			@Valid
			List<ArticleRequest> articles) {
	}

	@Schema(description = "精选文章条目")
	public record ArticleRequest(
			@Schema(description = "文章 ID", example = "1001", requiredMode = Schema.RequiredMode.REQUIRED)
			@NotNull(message = "{validation.ARTICLE_ID_REQUIRED}")
			Long articleId,
			@Schema(description = "是否作为横幅位展示", example = "false")
			Boolean banner) {
	}
}
