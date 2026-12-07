package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.net.URI;
import java.util.List;
import java.util.Locale;

public record TopicLink(String label, String kind, String target, Long articleId) {
	public TopicLink {
		label = text(label, 100);
		kind = kind == null || kind.isBlank() ? "EXTERNAL" : kind.toUpperCase(Locale.ROOT);
		target = target == null || target.isBlank() ? null : target.strip();
		if (!List.of("ARTICLE", "TOPIC", "EXTERNAL", "ANCHOR").contains(kind)) throw invalid(target);
		if ("ARTICLE".equals(kind)) {
			if ((articleId != null && articleId <= 0) || target != null) throw invalid(target);
		} else if (articleId != null || target == null) {
			if (articleId != null) throw invalid(target);
		} else {
		if (target.length() > 500) throw invalid(target);
		if (target.startsWith("/topics/")) {
			String slug=target.substring("/topics/".length());
			if (Topic.validateSlug(slug) == null) throw invalid(target);
			kind = "TOPIC";
		} else {
			if ("TOPIC".equals(kind) || ("ANCHOR".equals(kind) && !target.startsWith("#"))) throw invalid(target);
			try {
				URI uri = URI.create(target);
				if (!(target.matches("#[A-Za-z][A-Za-z0-9_-]{0,99}")
						|| ("EXTERNAL".equals(kind) && uri.isAbsolute() && uri.getHost() != null && ("http".equalsIgnoreCase(uri.getScheme())
						|| "https".equalsIgnoreCase(uri.getScheme()))))) throw new IllegalArgumentException("Unsupported link");
			} catch (IllegalArgumentException invalid) { throw invalid(target); }
			}
		}
	}
	/** 草稿可以只填一半；送审前链接文字与有效目标必须成对出现。 */
	public boolean completeForPublication() {
		return !label.isBlank() && ("ARTICLE".equals(kind) ? articleId != null : target != null);
	}
	private static BusinessException invalid(String target) {
		return new BusinessException(TopicErrorCode.TOPIC_INVALID_LINK, target);
	}
	static String text(String value, int max) {
		if (value == null) return "";
		String trimmed = value.strip();
		if (trimmed.length() > max) throw new BusinessException(TopicErrorCode.TOPIC_INVALID_DOCUMENT, "textTooLong");
		return trimmed;
	}
}
