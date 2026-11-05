package cn.tripcrm.cms.server.domain.column;

import java.util.List;
import java.util.Optional;

/** 出站端口：栏目的存放处。站点内唯一与隔离由仓储层强制（ADR-0001）。 */
public interface ColumnRepository {

	Optional<Column> findInSite(Long siteId, Long columnId);

	Optional<Column> findByCode(Long siteId, String code);

	List<Column> findAllBySite(Long siteId);

	Column insert(Column column);

	void revise(Column revised, long expectedVersion);

	/** 删除成功返回 true；栏目下仍有子栏目（含并发新增的子栏目）时返回 false。 */
	boolean delete(Long siteId, Long columnId);
}
