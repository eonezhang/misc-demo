package cn.tripcrm.cms.server.tag.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 出站端口：标签词表与"文章引用标签"的关联。站点内归一化名称唯一与隔离由仓储层强制（ADR-0001），
 * 所有查询都带站点谓词。引用按 tag id 存放，因此改名即时可见、合并可整批转移、删除可按引用保护。
 */
public interface TagRepository {

	Optional<Tag> findInSite(Long siteId, Long tagId);

	Optional<Tag> findByNormalizedName(Long siteId, String normalizedName);

	List<Tag> findAllBySite(Long siteId);

	/**
	 * 原子地"按归一化名称创建，已存在则什么都不做"，返回插入行数（1 新建 / 0 已存在）。
	 * 并发下两个同名词表只会创建一个，由 {@code on conflict do nothing} 裁定，不靠先查再写，
	 * 也不把约束冲突变成 500（与 V5 的 insertIfAbsent 同一手法）。
	 */
	int insertIfAbsent(Tag tag);

	/** 仅当库里版本仍是 expectedVersion 时推进；否则抛版本冲突，改名撞唯一约束抛名称冲突。 */
	void revise(Tag revised, long expectedVersion);

	long referenceCount(Long siteId, Long tagId);

	/** 一次取回本站每个标签的引用数，供词表列表展示（tagId -> 数量）。 */
	Map<Long, Integer> referenceCounts(Long siteId);

	/** 合并：把 source 的全部引用转到 target（同一文章重复引用去重），再删掉 source 的引用。 */
	void transferReferences(Long siteId, Long sourceTagId, Long targetTagId);

	/** 仅当标签没有任何引用时物理删除；否则返回 false（并发新增引用时同样落败）。 */
	boolean deleteIfUnreferenced(Long siteId, Long tagId);

	/** 读取某篇文章当前挂的标签（按 id 升序，改名即时可见）。 */
	List<Tag> findArticleTags(Long siteId, Long articleId);

	/** 批量读取多篇文章的标签（按文章分组、组内按 id 升序），供列表与首页一次取回。 */
	Map<Long, List<Tag>> findTagsForArticles(Long siteId, List<Long> articleIds);

	/** 用给定 tag id 整体替换一篇文章的标签集合；空集合即摘掉全部标签。 */
	void replaceArticleTags(Long siteId, Long articleId, List<Long> tagIds);
}
