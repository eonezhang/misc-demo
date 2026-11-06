package cn.tripcrm.cms.server.domain.media;

/**
 * 出站端口：媒体资产的持久化。隔离由仓储层强制——每个查询都必须带站点谓词，
 * 不依赖调用方自觉（spec §运行时）。
 */
public interface MediaAssetRepository {

	/** 插入一条新资产并返回带 id 的实体。 */
	MediaAsset save(MediaAsset asset);

	/** 按站点 + 筛选条件分页，默认按上传时间倒序。 */
	MediaAssetPage findPage(Long siteId, MediaFilter filter, int page, int size);
}
