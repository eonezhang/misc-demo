package cn.tripcrm.cms.server.wechat.infrastructure.render;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WechatHtmlToMarkdownConverterTest {

	private final WechatHtmlToMarkdownConverter converter = new WechatHtmlToMarkdownConverter();

	@Test
	void convertsCommonWeChatMarkupToSafeEditableMarkdown() {
		String html = """
				<script>alert('x')</script>
				<h2>标题</h2>
				<p>段落 <strong>加粗</strong> 与 <a href="https://example.com">链接</a></p>
				<img data-src="http://mmbiz.qpic.cn/pic.jpg" alt="配图">
				<ul><li>第一项</li><li>第二项</li></ul>
				<blockquote>引用</blockquote>
				<pre><code>int x = 1;</code></pre>
				""";

		String markdown = converter.toMarkdown(html);

		assertThat(markdown).contains("## 标题")
				.contains("**加粗**")
				.contains("[链接](https://example.com)")
				.contains("![配图](http://mmbiz.qpic.cn/pic.jpg)")
				.contains("- 第一项", "- 第二项")
				.contains("> 引用")
				.contains("```")
				.contains("int x = 1;");
		assertThat(markdown).doesNotContain("<script", "alert(", "<p>", "<img", "<ul");
	}

	@Test
	void dropsStyleAndKeepsLazyImageSource() {
		String markdown = converter.toMarkdown(
				"<style>.x{color:red}</style><section><img src=\"about:blank\" data-src=\"https://mmbiz.qpic.cn/a.png\"></section>");
		assertThat(markdown).contains("![](https://mmbiz.qpic.cn/a.png)").doesNotContain("color:red");
	}
}
