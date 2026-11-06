package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigRepository;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 读路径的媒体地址拼装（ADR-0005）：HTML 里只存 {@code media://<id>} 占位，
 * 下发前替换成"站点配置的媒体访问前缀 + 库内相对地址"。渲染与净化仍只在写路径。
 *
 * <p>前缀缺失时占位原样保留并记一条 WARN：坏图必须是可见、可查的故障，
 * 不能被悄悄裁掉，也不能让整篇文章 503。
 */
@Component
public class PublicMediaUrls {

	private static final Logger LOGGER = LoggerFactory.getLogger(PublicMediaUrls.class);
	private static final Pattern PLACEHOLDER = Pattern.compile("media://(\\d+)");

	private final SiteConfigRepository configs;
	private final MediaAssetRepository media;

	public PublicMediaUrls(SiteConfigRepository configs, MediaAssetRepository media) {
		this.configs = configs;
		this.media = media;
	}

	/** 站点是否配置了媒体访问前缀；没有配置时前台无法拼出任何绝对地址。 */
	public Optional<String> prefix(Site site) {
		return configs.find(site.id(), SiteConfigKey.MEDIA_ACCESS_PREFIX)
				.map(item -> ((SiteConfigValue.Text) item.value()).value())
				.filter(value -> !value.isBlank());
	}

	/**
	 * 把正文两种形态里的媒体占位替换成完整地址；未知媒体与未配置前缀都保留占位。
	 * 前缀缺失时整篇只告警一次（同一个响应里 HTML 与 Markdown 不会各响一次）。
	 */
	public ResolvedBody resolveBody(Site site, String html, String markdown) {
		if (!hasPlaceholder(html) && !hasPlaceholder(markdown)) {
			return new ResolvedBody(html, markdown);
		}
		Optional<String> prefix = prefix(site);
		if (prefix.isEmpty()) {
			LOGGER.warn("site {} has no mediaAccessPrefix configured; leaving media:// placeholders in the article body",
					site.siteCode());
			return new ResolvedBody(html, markdown);
		}
		return new ResolvedBody(replace(html, site.id(), prefix.get()),
				replace(markdown, site.id(), prefix.get()));
	}

	/** 封面地址：没有媒体、没有前缀或媒体不在本站时返回 null，由前台自行降级。 */
	public String coverUrl(Site site, Long coverMediaId) {
		if (coverMediaId == null) {
			return null;
		}
		return prefix(site)
				.flatMap(prefix -> media.findInSite(site.id(), coverMediaId)
						.map(asset -> absolute(prefix, asset.relativeAddress())))
				.orElse(null);
	}

	/** 站点配置保证前缀以 https:// 开头且结尾无斜杠，拼法因此只有一个分隔符。 */
	private static String absolute(String prefix, String relativeAddress) {
		return prefix + "/" + relativeAddress;
	}

	private static boolean hasPlaceholder(String text) {
		return text != null && text.contains("media://");
	}

	private String replace(String text, Long siteId, String prefix) {
		if (!hasPlaceholder(text)) {
			return text;
		}
		Matcher matcher = PLACEHOLDER.matcher(text);
		StringBuilder resolved = new StringBuilder();
		while (matcher.find()) {
			long mediaId = Long.parseLong(matcher.group(1));
			String replacement = media.findInSite(siteId, mediaId)
					.map(asset -> absolute(prefix, asset.relativeAddress()))
					// 引用已经被删除的媒体时保留占位：与"前缀缺失"同样可见、可查，但不是错误。
					.orElse(matcher.group(0));
			matcher.appendReplacement(resolved, Matcher.quoteReplacement(replacement));
		}
		matcher.appendTail(resolved);
		return resolved.toString();
	}

	/** 一篇正文的两种形态：替换过媒体地址，或原样保留占位。 */
	public record ResolvedBody(String html, String markdown) {
	}
}
