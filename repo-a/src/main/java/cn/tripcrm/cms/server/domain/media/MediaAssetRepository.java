package cn.tripcrm.cms.server.domain.media;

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

	/** 按站点 + id 读取：正文引用的媒体必须属于当前站点，别的站点的 id 视为不存在。 */
	Optional<MediaAsset> findInSite(Long siteId, Long mediaId);
}
