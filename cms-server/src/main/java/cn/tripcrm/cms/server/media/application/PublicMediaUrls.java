package cn.tripcrm.cms.server.media.application;

import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.site.application.SiteConfiguration;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 站点内媒体引用核验与读路径地址拼装（ADR-0005）：HTML 里只存 {@code media://<id>} 占位，
 * 下发前批量替换成"站点配置的媒体访问前缀 + 库内相对地址"。渲染与净化仍只在写路径。
 *
 * <p>前缀缺失时占位原样保留并记一条 WARN：坏图必须是可见、可查的故障，
 * 不能被悄悄裁掉，也不能让整篇文章 503。
 *
 * <p>刻意的已知风险（ADR-0005 与 docs/operations.md，不要"顺手修掉"）：这里拼出的只是
 * "前缀 + 相对地址"，由 nginx 无鉴权直出，任何知道地址的人都能永久取到文件，包括未发布与
 * 已撤回内容的配图。读取侧不签名、不鉴权、不做流式接口；唯一防线是不可猜的文件名与 nginx
 * 关闭目录列表。前缀缺失时前台裂图同样是刻意暴露的可见故障，而不是被裁掉或被 503 掩盖。
 */
@Component
public class PublicMediaUrls {

	private static final Logger LOGGER = LoggerFactory.getLogger(PublicMediaUrls.class);
	private static final Pattern PLACEHOLDER = Pattern.compile("media://(\\d+)");

	private final SiteConfiguration configs;
	private final MediaAssetRepository media;

	public PublicMediaUrls(SiteConfiguration configs, MediaAssetRepository media) {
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
	 * 批量核验给定媒体 ID 集合在本站是否全部存在且未软删，按升序返回缺失（含他站或已删除）的 ID。
	 * 供草稿警告、提审硬校验与结构性引用校验共用同一次批量查库。
	 */
	public Set<Long> findMissingIds(Site site, Collection<Long> mediaIds) {
		if (mediaIds == null || mediaIds.isEmpty()) {
			return Set.of();
		}
		Set<Long> ordered = new TreeSet<>();
		for (Long id : mediaIds) {
			if (id != null) {
				ordered.add(id);
			}
		}
		if (ordered.isEmpty()) {
			return Set.of();
		}
		Map<Long, MediaAsset> existing = media.findAllInSite(site.id(), ordered);
		ordered.removeAll(existing.keySet());
		return Collections.unmodifiableSet(ordered);
	}

	/**
	 * 把正文两种形态里的媒体占位一次性批量替换成完整地址；未知媒体与未配置前缀都保留占位。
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
		Set<Long> referencedIds = new LinkedHashSet<>();
		collectPlaceholderIds(html, referencedIds);
		collectPlaceholderIds(markdown, referencedIds);
		Map<Long, MediaAsset> assets = media.findAllInSite(site.id(), referencedIds);
		return new ResolvedBody(replace(html, assets, prefix.get()),
				replace(markdown, assets, prefix.get()));
	}

	/** 封面地址：没有媒体、没有前缀或媒体不在本站时返回 null，由消费方自行降级。 */
	public String coverUrl(Site site, Long coverMediaId) {
		if (coverMediaId == null) {
			return null;
		}
		return coverUrls(site, Set.of(coverMediaId)).get(coverMediaId);
	}

	/** 批量解析封面完整地址：一次查库服务列表、首页与审核队列卡片。 */
	public Map<Long, String> coverUrls(Site site, Collection<Long> coverMediaIds) {
		if (coverMediaIds == null || coverMediaIds.isEmpty()) {
			return Map.of();
		}
		Set<Long> distinctIds = coverMediaIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
		if (distinctIds.isEmpty()) {
			return Map.of();
		}
		return prefix(site)
				.map(prefix -> media.findAllInSite(site.id(), distinctIds).entrySet().stream()
						.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
								entry -> absolute(prefix, entry.getValue().relativeAddress()))))
				.orElse(Map.of());
	}

	/** 站点配置保证前缀以 https:// 开头且结尾无斜杠，拼法因此只有一个分隔符。 */
	private static String absolute(String prefix, String relativeAddress) {
		return prefix + "/" + relativeAddress;
	}

	private static boolean hasPlaceholder(String text) {
		return text != null && text.contains("media://");
	}

	private static void collectPlaceholderIds(String text, Set<Long> target) {
		if (!hasPlaceholder(text)) {
			return;
		}
		Matcher matcher = PLACEHOLDER.matcher(text);
		while (matcher.find()) {
			target.add(Long.parseLong(matcher.group(1)));
		}
	}

	private static String replace(String text, Map<Long, MediaAsset> assets, String prefix) {
		if (!hasPlaceholder(text)) {
			return text;
		}
		Matcher matcher = PLACEHOLDER.matcher(text);
		StringBuilder resolved = new StringBuilder();
		while (matcher.find()) {
			long mediaId = Long.parseLong(matcher.group(1));
			MediaAsset asset = assets.get(mediaId);
			// 引用已经被删除或不存在的媒体时保留占位：与"前缀缺失"同样可见、可查，但不是错误。
			String replacement = asset == null
					? matcher.group(0)
					: absolute(prefix, asset.relativeAddress());
			matcher.appendReplacement(resolved, Matcher.quoteReplacement(replacement));
		}
		matcher.appendTail(resolved);
		return resolved.toString();
	}

	/** 一篇正文的两种形态：替换过媒体地址，或原样保留占位。 */
	public record ResolvedBody(String html, String markdown) {
	}
}
