package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.application.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.domain.media.MediaAsset;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.media.MediaHasReferencesException;
import cn.tripcrm.cms.server.domain.media.MediaNotFoundException;
import cn.tripcrm.cms.server.domain.media.MediaStorage;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.staff.Permission;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/**
 * 媒体删除用例（工单 14）。授权在应用层：是本站成员且持 media:delete 才能删，
 * 非成员统一 404。被任何未软删文章的 Revision 或 PublishedVersion 引用的媒体一律 409。
 *
 * <p>删除是软删（停用）：数据库行保留、只写 deleted_at，由仓储层的"无引用"守卫在一次
 * 原子更新里裁定；文件由 {@link MediaStorage} 端口移除，业务代码不碰文件系统。行不能物理
 * 删除——封面/SEO 分享图外键仍指向它，且文章软删后这些 Revision/PublishedVersion 行还在库里。
 */
@Service
public class MediaDeletionService {

	private final SiteContextAuthorizer authorizer;
	private final MediaAssetRepository media;
	private final MediaStorage storage;
	private final Clock clock;

	public MediaDeletionService(SiteContextAuthorizer authorizer, MediaAssetRepository media,
			MediaStorage storage, Clock clock) {
		this.authorizer = authorizer;
		this.media = media;
		this.storage = storage;
		this.clock = clock;
	}

	public void delete(String siteCode, Long actorId, Long mediaId) {
		Site site = requireDeleter(siteCode, actorId);
		MediaAsset asset = media.findInSite(site.id(), mediaId)
				.orElseThrow(() -> new MediaNotFoundException(mediaId));

		if (!media.deleteIfUnreferenced(site.id(), mediaId, Instant.now(clock))) {
			// 刚读到一份有效媒体，带守卫的更新却没命中：要么并发新增了引用，要么已被并发删除。
			// 重读一次区分二者——已删除的媒体在本站读取里等同于不存在。
			if (media.findInSite(site.id(), mediaId).isEmpty()) {
				throw new MediaNotFoundException(mediaId);
			}
			throw new MediaHasReferencesException(mediaId);
		}

		// 行已提交为删除态；文件删除是一次 unlink（不流式、不长时间占用连接），
		// 经存储端口移除原图与缩略图。音视频没有缩略图地址。
		storage.delete(asset.relativeAddress());
		if (asset.thumbnailRelativeAddress() != null) {
			storage.delete(asset.thumbnailRelativeAddress());
		}
	}

	private Site requireDeleter(String siteCode, Long actorId) {
		return authorizer.requirePermission(siteCode, actorId, Permission.MEDIA_DELETE,
				MediaAccessDeniedException::new);
	}
}
