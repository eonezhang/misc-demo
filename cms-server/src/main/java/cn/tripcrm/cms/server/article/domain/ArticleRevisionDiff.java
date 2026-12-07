package cn.tripcrm.cms.server.article.domain;

import cn.tripcrm.cms.server.article.domain.value.ArticleContent;
import cn.tripcrm.cms.server.article.domain.value.SeoMetadata;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 当前线上版本与活动 Revision 之间的结构化差异（工单 16）：一次算出字段级旧值/新值、
 * 标签增删与 LF 归一化后的正文行级片段。纯计算、不落库、不比较 HTML、不含框架类型。
 *
 * <p>线上基准缺失（首次发布）时所有字段都视为新增；基准存在时每行只属于
 * UNCHANGED / ADDED / REMOVED 之一，相邻同类行合并成一段供前端渲染。
 */
public record ArticleRevisionDiff(List<FieldDifference> fields, TagDifference tags, BodyDifference body) {

	/** 行级 LCS 矩阵的上界；超限时退化为整段移除 + 整段新增，仍是确定性的行级差异。 */
	private static final long MAX_LINE_MATRIX = 4_000_000L;

	/** 参与比较的一侧：内容快照与它当时的结构属性。 */
	public record Side(String slug, Long columnId, List<TagRef> tags, ArticleContent content) {
	}

	public record TagRef(Long id, String name) {
	}

	public record FieldDifference(String field, Object oldValue, Object newValue, boolean changed) {
	}

	public record TagDifference(List<TagRef> added, List<TagRef> removed, List<TagRef> current) {
	}

	public record LineSegment(String kind, List<String> lines) {
	}

	public record BodyDifference(String baselineMarkdown, String revisionMarkdown,
			List<LineSegment> lineDiffs) {
	}

	public static ArticleRevisionDiff compare(Side baseline, Side revision) {
		Objects.requireNonNull(revision, "revision");
		return new ArticleRevisionDiff(fieldDifferences(baseline, revision),
				tagDifference(baseline, revision), bodyDifference(baseline, revision));
	}

	private static List<FieldDifference> fieldDifferences(Side baseline, Side revision) {
		ArticleContent before = baseline == null ? null : baseline.content();
		ArticleContent after = revision.content();
		SeoMetadata seoBefore = before == null ? null : before.seo();
		SeoMetadata seoAfter = after.seo();
		return List.of(
				field("title", before == null ? null : before.title(), after.title()),
				field("summary", before == null ? null : before.summary(), after.summary()),
				field("slug", baseline == null ? null : baseline.slug(), revision.slug()),
				field("columnId", baseline == null ? null : baseline.columnId(), revision.columnId()),
				field("coverMediaId", before == null ? null : before.coverMediaId(), after.coverMediaId()),
				field("accessPolicy", before == null ? null : before.accessPolicy().name(),
						after.accessPolicy().name()),
				field("seoTitle", seoBefore == null ? null : seoBefore.title(), seoAfter.title()),
				field("seoDescription", seoBefore == null ? null : seoBefore.description(),
						seoAfter.description()),
				field("seoKeywords", seoBefore == null ? null : seoBefore.keywords(), seoAfter.keywords()),
				field("seoShareImageMediaId", seoBefore == null ? null : seoBefore.shareImageMediaId(),
						seoAfter.shareImageMediaId()));
	}

	private static FieldDifference field(String name, Object oldValue, Object newValue) {
		return new FieldDifference(name, oldValue, newValue, !Objects.equals(oldValue, newValue));
	}

	private static TagDifference tagDifference(Side baseline, Side revision) {
		List<TagRef> before = baseline == null ? List.of() : baseline.tags();
		List<TagRef> after = revision.tags();
		Map<Long, TagRef> beforeById = new LinkedHashMap<>();
		Map<Long, TagRef> afterById = new LinkedHashMap<>();
		before.forEach(tag -> beforeById.put(tag.id(), tag));
		after.forEach(tag -> afterById.put(tag.id(), tag));
		List<TagRef> added = after.stream().filter(tag -> !beforeById.containsKey(tag.id())).toList();
		List<TagRef> removed = before.stream().filter(tag -> !afterById.containsKey(tag.id())).toList();
		return new TagDifference(added, removed, after);
	}

	private static BodyDifference bodyDifference(Side baseline, Side revision) {
		String beforeText = baseline == null ? "" : baseline.content().bodyMarkdown();
		String afterText = revision.content().bodyMarkdown();
		return new BodyDifference(beforeText, afterText,
				diffLines(lines(beforeText), lines(afterText)));
	}

	/** CRLF 与 CR 一律折算成 LF，再按 LF 切行；空正文不产生任何行。 */
	private static List<String> lines(String markdown) {
		if (markdown == null || markdown.isEmpty()) {
			return List.of();
		}
		return List.of(markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1));
	}

	private static List<LineSegment> diffLines(List<String> before, List<String> after) {
		int n = before.size();
		int m = after.size();
		if ((long) n * m > MAX_LINE_MATRIX) {
			List<LineSegment> fallback = new ArrayList<>();
			if (n > 0) {
				fallback.add(new LineSegment("REMOVED", before));
			}
			if (m > 0) {
				fallback.add(new LineSegment("ADDED", after));
			}
			return List.copyOf(fallback);
		}
		int[][] lcs = new int[n + 1][m + 1];
		for (int i = n - 1; i >= 0; i--) {
			for (int j = m - 1; j >= 0; j--) {
				lcs[i][j] = before.get(i).equals(after.get(j))
						? lcs[i + 1][j + 1] + 1
						: Math.max(lcs[i + 1][j], lcs[i][j + 1]);
			}
		}
		List<LineSegment> segments = new ArrayList<>();
		String currentKind = null;
		List<String> currentLines = new ArrayList<>();
		int i = 0;
		int j = 0;
		while (i < n || j < m) {
			String kind;
			String line;
			if (i < n && j < m && before.get(i).equals(after.get(j))) {
				kind = "UNCHANGED";
				line = before.get(i);
				i++;
				j++;
			} else if (j < m && (i == n || lcs[i][j + 1] >= lcs[i + 1][j])) {
				kind = "ADDED";
				line = after.get(j);
				j++;
			} else {
				kind = "REMOVED";
				line = before.get(i);
				i++;
			}
			if (!kind.equals(currentKind)) {
				if (currentKind != null) {
					segments.add(new LineSegment(currentKind, List.copyOf(currentLines)));
				}
				currentKind = kind;
				currentLines = new ArrayList<>();
			}
			currentLines.add(line);
		}
		if (currentKind != null) {
			segments.add(new LineSegment(currentKind, List.copyOf(currentLines)));
		}
		return List.copyOf(segments);
	}
}
