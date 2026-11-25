package cn.tripcrm.cms.server.media.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * 出站端口：媒体资产的持久化。隔离由仓储层强制——每个查询都必须带站点谓词，
 * 不依赖调用方自觉（spec §运行时）。
 */
public interface MediaAssetRepository {

	/** 插入一条新资产并返回带 id 的实体。 */
	MediaAsset save(MediaAsset asset);

	/** 按站点 + 筛选条件分页，默认按上传时间倒序。 */
	MediaAssetPage findPage(Long siteId, MediaFilter filter, int page, int size);

	/** 按站点 + id 读取：正文引用的媒体必须属于当前站点，别的站点的 id 视为不存在。
	 * 已删除/停用的媒体一律视为不存在（工单 14）。 */
	Optional<MediaAsset> findInSite(Long siteId, Long mediaId);

	/** 按站点批量读取仍未删除的媒体，用于正文多占位替换、引用批量核验与列表封面拼装。 */
	Map<Long, MediaAsset> findAllInSite(Long siteId, Collection<Long> mediaIds);

	/**
	 * 删除（软删）一份仍未删除的媒体，当且仅当没有任何未软删文章的 Revision 或
	 * PublishedVersion 引用它。引用判定与更新在同一条语句里完成，兜住并发新增引用。
	 * 返回是否真的删除成功；未成功由调用方区分"仍有引用"与"已被并发删除"。
	 */
	boolean deleteIfUnreferenced(Long siteId, Long mediaId, Instant deletedAt);
}
