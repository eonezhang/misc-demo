package cn.tripcrm.cms.server.wechat.interfaces.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "公众号内容预览响应")
public record WechatPreviewResponse(long articleId, long articleVersion, String title, String author,
		String digest, String contentHtml, String contentSourceUrl, CoverView cover, List<ImageView> images,
		List<IssueView> warnings, List<IssueView> blockingProblems, boolean syncable) {

	public record CoverView(long mediaId, String url, long bytes, boolean needsUpload) {
	}

	public record ImageView(long mediaId, long bytes, boolean needsUpload, boolean willCompress) {
	}

	public record IssueView(String code, String message, String field) {
	}
}
