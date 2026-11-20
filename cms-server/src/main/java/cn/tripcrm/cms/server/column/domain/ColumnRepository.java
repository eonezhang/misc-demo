package cn.tripcrm.cms.server.column.domain;

import java.util.List;
import java.util.Optional;

/** 出站端口：栏目的存放处。站点内唯一与隔离由仓储层强制（ADR-0001）。 */
public interface ColumnRepository {

	Optional<Column> findInSite(Long siteId, Long columnId);

	Optional<Column> findByCode(Long siteId, String code);

	List<Column> findAllBySite(Long siteId);

	Column insert(Column column);

	void revise(Column revised, long expectedVersion);

	/**
	 * 栏目下是否还有文章（含软删的历史文章）——只要有引用就不能物理删除，只能停用。
	 * 与删除同一条语句里的 not exists 一起，保证并发新增文章时删除落败而不是留下孤儿。
	 */
	boolean hasArticles(Long siteId, Long columnId);

	/** 删除成功返回 true；栏目下仍有子栏目或文章（含并发新增的）时返回 false。 */
	boolean delete(Long siteId, Long columnId);
}
