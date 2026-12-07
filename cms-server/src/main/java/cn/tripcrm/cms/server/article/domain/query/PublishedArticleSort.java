package cn.tripcrm.cms.server.article.domain.query;

import java.util.Arrays;
import java.util.Optional;

/**
 * 前台列表允许的排序字段白名单（spec §API 契约：可排 publishedAt、views）。
 * 与后台一致用前缀表达方向：不带前缀为升序，{@code -} 前缀为降序；默认按发布时间降序。
 * 任何其他字段都在这里解析失败，由上层回 400，而不是被静默忽略或拼进 SQL。
 */
public enum PublishedArticleSort {

	PUBLISHED_AT_ASC("publishedAt", true),
	PUBLISHED_AT_DESC("publishedAt", false),
	VIEWS_ASC("views", true),
	VIEWS_DESC("views", false);

	private static final PublishedArticleSort DEFAULT = PUBLISHED_AT_DESC;

	private final String field;
	private final boolean ascending;

	PublishedArticleSort(String field, boolean ascending) {
		this.field = field;
		this.ascending = ascending;
	}

	public String field() {
		return field;
	}

	public boolean ascending() {
		return ascending;
	}

	public static Optional<PublishedArticleSort> parse(String raw) {
		if (raw == null || raw.isBlank()) {
			return Optional.of(DEFAULT);
		}
		String trimmed = raw.strip();
		boolean descending = trimmed.startsWith("-");
		String field = descending ? trimmed.substring(1) : trimmed;
		return Arrays.stream(values())
				.filter(sort -> sort.field.equals(field) && sort.ascending != descending)
				.findFirst();
	}
}
