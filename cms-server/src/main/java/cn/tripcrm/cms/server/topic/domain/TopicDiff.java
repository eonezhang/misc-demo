package cn.tripcrm.cms.server.topic.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 线上快照与活动 Revision 的审核差异，不包含公开页面的渲染逻辑。 */
public record TopicDiff(boolean titleChanged, boolean seoChanged, int sectionCountBefore, int sectionCountAfter,
		List<String> sectionOrderBefore, List<String> sectionOrderAfter, List<BlockChange> blocks,
		TopicContent published, TopicContent revision) {
	public static TopicDiff between(TopicContent published, TopicContent revision) {
		Map<String, LocatedBlock> before = locate(published);
		Map<String, LocatedBlock> after = locate(revision);
		Map<String, LocatedBlock> ordered = new LinkedHashMap<>(before);
		after.forEach(ordered::put);
		List<BlockChange> blocks = new ArrayList<>();
		ordered.forEach((key, ignored) -> {
			ContentBlock old = before.containsKey(key) ? before.get(key).block() : null;
			ContentBlock next = after.containsKey(key) ? after.get(key).block() : null;
			String change = changeOf(old, next, before.get(key), after.get(key));
			if (change != null) {
				ContentBlock value = next == null ? old : next;
				LocatedBlock position = after.containsKey(key) ? after.get(key) : before.get(key);
				blocks.add(new BlockChange(key, typeOf(value), position.label(), change));
			}
		});
		return new TopicDiff(published != null && !Objects.equals(published.title(), revision.title()),
				published != null && !Objects.equals(published.seo(), revision.seo()),
				published == null ? 0 : published.sections().size(), revision.sections().size(), keys(published),
				keys(revision), List.copyOf(blocks), published, revision);
	}

	private static String changeOf(ContentBlock before, ContentBlock after, LocatedBlock oldPosition,
			LocatedBlock newPosition) {
		if (before == null) return "ADDED";
		if (after == null) return "REMOVED";
		if (!before.equals(after)) return "CONTENT_AND_REFERENCES";
		return oldPosition.label().equals(newPosition.label()) ? null : "MOVED";
	}

	private static Map<String, LocatedBlock> locate(TopicContent content) {
		Map<String, LocatedBlock> result = new LinkedHashMap<>();
		if (content == null) return result;
		for (int section = 0; section < content.sections().size(); section++) {
			List<ContentBlock> blocks = content.sections().get(section).blocks();
			for (int slot = 0; slot < blocks.size(); slot++)
				result.put(blocks.get(slot).key(), new LocatedBlock(blocks.get(slot), (section + 1) + "." + (slot + 1)));
		}
		return result;
	}

	private static List<String> keys(TopicContent content) {
		return content == null ? List.of() : content.sections().stream().map(Section::key).toList();
	}

	private static String typeOf(ContentBlock block) {
		return switch (block) {
			case ContentBlock.Hero ignored -> "HERO";
			case ContentBlock.RichText ignored -> "RICH_TEXT";
			case ContentBlock.Media ignored -> "MEDIA";
			case ContentBlock.ArticleList ignored -> "ARTICLE_LIST";
			case ContentBlock.Promotion ignored -> "PROMOTION";
			case ContentBlock.ActionGroup ignored -> "ACTION_GROUP";
		};
	}

	private record LocatedBlock(ContentBlock block, String label) {}
	public record BlockChange(String key, String type, String position, String change) {}
}
