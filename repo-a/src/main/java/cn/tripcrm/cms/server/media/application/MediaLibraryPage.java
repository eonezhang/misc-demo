package cn.tripcrm.cms.server.media.application;

import java.util.List;

/** 媒体库一页读模型：当前页与匹配总数，分页信封由接口层组装。 */
public record MediaLibraryPage(List<MediaAssetView> items, long total) {
}
