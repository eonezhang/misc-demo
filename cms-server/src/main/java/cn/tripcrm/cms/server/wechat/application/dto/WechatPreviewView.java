package cn.tripcrm.cms.server.wechat.application.dto;

import java.util.List;

/** 内容预览读模型：只看得见将发送什么与有多少图片要上传，不触发任何外部调用。 */
public record WechatPreviewView(long articleId, long articleVersion, String title, String author,
		String digest, String contentHtml, String contentSourceUrl, CoverView cover,
		List<ImageView> images, List<IssueView> warnings, List<IssueView> blockingProblems,
		boolean syncable) {

	public record CoverView(long mediaId, String url, long bytes, boolean needsUpload) {
	}

	public record ImageView(long mediaId, long bytes, boolean needsUpload, boolean willCompress) {
	}

	public record IssueView(String code, String message, String field) {
	}
}
