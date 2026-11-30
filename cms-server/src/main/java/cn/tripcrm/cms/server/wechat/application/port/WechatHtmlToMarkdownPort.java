package cn.tripcrm.cms.server.wechat.application.port;

/** 出站端口：把公众号 HTML 转为受限但可编辑的 Markdown；纯本地转换，不访问网络。 */
public interface WechatHtmlToMarkdownPort {

	String toMarkdown(String html);
}
