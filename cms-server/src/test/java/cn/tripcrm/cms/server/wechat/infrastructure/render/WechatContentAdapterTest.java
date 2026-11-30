package cn.tripcrm.cms.server.wechat.infrastructure.render;

import cn.tripcrm.cms.server.wechat.domain.value.WechatAdaptedContent;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WechatContentAdapterTest {

	private final WechatContentAdapter adapter = new WechatContentAdapter();

	@Test
	void adaptsBodyToWeChatHtmlAndKeepsMediaTokens() {
		WechatArticleSource source = source("""
				<script>alert('x')</script>
				<p style="color:red" class="evil">正文 <a href="https://outside.example/x">外链</a></p>
				<img src="media://42" alt="配图">
				""");
		WechatAdaptedContent result = adapter.adapt(source, "编辑部", "https://cms.example");

		assertThat(result.html()).contains("<p>正文 <a>外链</a></p>");
		assertThat(result.html()).doesNotContain("<script", "class=", "style=\"color:red\"");
		assertThat(result.images()).extracting("mediaId").containsExactly(42L);
		assertThat(result.html()).contains(result.images().get(0).placeholder());
		assertThat(result.issues()).extracting("code").contains("EXTERNAL_LINK_FLATTENED");
		assertThat(result.hasBlockingIssues()).isFalse();
	}

	@Test
	void truncatesOverlongTitleAndDigestWithWarnings() {
		String longText = "字".repeat(200);
		WechatArticleSource longSource = new WechatArticleSource(1L, 100L, 1L, 9L, "my-slug",
				longText, longText, "正文", 42L, "FREE", "https://cms.example/articles/my-slug");
		WechatAdaptedContent result = adapter.adapt(longSource, "编辑部", null);

		assertThat(result.title()).hasSize(64);
		assertThat(result.digest()).hasSize(120);
		assertThat(result.issues()).extracting("code").contains("WECHAT_TITLE_TRUNCATED", "WECHAT_DIGEST_TRUNCATED");
	}

	private static WechatArticleSource source(String bodyHtml) {
		return new WechatArticleSource(1L, 100L, 1L, 9L, "my-slug", "标题", "摘要", bodyHtml,
				42L, "FREE", "https://cms.example/articles/my-slug");
	}
}
