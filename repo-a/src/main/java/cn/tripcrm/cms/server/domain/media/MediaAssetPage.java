package cn.tripcrm.cms.server.domain.media;

import java.util.List;

/** 媒体库一页：当前页条目与匹配总数（分页信封由接口层组装）。 */
public record MediaAssetPage(List<MediaAsset> items, long total) {
}
