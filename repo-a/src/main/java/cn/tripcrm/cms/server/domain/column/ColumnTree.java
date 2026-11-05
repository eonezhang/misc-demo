package cn.tripcrm.cms.server.domain.column;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 由栏目直接生成的树（导航即栏目，无独立菜单实体）。of(list) 组装出含停用栏目的完整树，
 * 供后台维护；navigation() 投影出前台可见的子树——只留启用栏目，停用父栏目的子栏目一并消失。
 * 同层按 sortOrder 升序、再按 id 升序，保证输出稳定。
 */
public final class ColumnTree {

	/** 树上的一个节点：栏目字段加上下层子节点。 */
	public record Node(Long id, String code, String name, int sortOrder, boolean enabled, long version,
			List<Node> children) {
	}

	private final List<Node> roots;

	private ColumnTree(List<Node> roots) {
		this.roots = List.copyOf(roots);
	}

	public static ColumnTree of(List<Column> columns) {
		Map<Long, List<Column>> byParent = columns.stream()
				.collect(Collectors.groupingBy(column -> column.parentId() == null ? 0L : column.parentId()));
		// 顶层栏目的 parentId 为 null，归到 0 这个不可能是真实 id 的键下。
		return new ColumnTree(assemble(byParent.getOrDefault(0L, List.of()), byParent));
	}

	private static List<Node> assemble(List<Column> sameLevel, Map<Long, List<Column>> byParent) {
		return ordered(sameLevel).stream()
				.map(column -> new Node(column.id(), column.code(), column.name(), column.sortOrder(),
						column.enabled(), column.version(), assemble(byParent.getOrDefault(column.id(), List.of()),
								byParent)))
				.toList();
	}

	private static List<Column> ordered(List<Column> columns) {
		return columns.stream()
				.sorted(Comparator.comparingInt(Column::sortOrder).thenComparing(Column::id))
				.toList();
	}

	/** 前台投影：启用栏目才可见；父栏目停用时它的整棵子树对前台消失。 */
	public ColumnTree navigation() {
		return new ColumnTree(roots.stream().map(ColumnTree::visible).flatMap(List::stream).toList());
	}

	private static List<Node> visible(Node node) {
		if (!node.enabled()) {
			return List.of();
		}
		List<Node> children = node.children().stream().map(ColumnTree::visible)
				.flatMap(List::stream).toList();
		return List.of(new Node(node.id(), node.code(), node.name(), node.sortOrder(), node.enabled(),
				node.version(), children));
	}

	public List<Node> roots() {
		return roots;
	}
}
