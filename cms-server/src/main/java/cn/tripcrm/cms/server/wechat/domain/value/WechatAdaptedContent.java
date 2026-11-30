package cn.tripcrm.cms.server.wechat.domain.value;

import java.util.List;

/**
 * CMS 正文到公众号正文的适配结果。html 中仍保留 {@link WechatImageSlot#placeholder()} 令牌，
 * 由任务执行器读取字节、上传并用微信 URL 原地替换；适配阶段不访问网络和媒体文件字节。
 */
public record WechatAdaptedContent(String title, String author, String digest, String html,
		List<WechatImageSlot> images, List<WechatContentIssue> issues) {

	public WechatAdaptedContent {
		images = List.copyOf(images);
		issues = List.copyOf(issues);
	}

	public boolean hasBlockingIssues() {
		return issues.stream().anyMatch(WechatContentIssue::blocking);
	}

	public String firstBlockingCode() {
		return issues.stream().filter(WechatContentIssue::blocking)
				.map(WechatContentIssue::code).findFirst().orElse(null);
	}
}
