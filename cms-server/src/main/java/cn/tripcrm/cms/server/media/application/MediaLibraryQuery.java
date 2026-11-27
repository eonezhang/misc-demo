package cn.tripcrm.cms.server.media.application;

import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetPage;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.media.domain.MediaFilter;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 媒体库检索（工单 07）。读只要求"是本站成员"——后台所有账号共享同一媒体库、不按人隔离；
 * uploaderId 只作留痕筛选，不作为可见性边界。非成员统一 404。
 */
@Service
public class MediaLibraryQuery {

	private final SiteContextAuthorizer authorizer;
	private final MediaAssetRepository repository;
	private final StaffUsernameResolver usernameResolver;

	public MediaLibraryQuery(SiteContextAuthorizer authorizer,
			MediaAssetRepository repository, StaffUsernameResolver usernameResolver) {
		this.authorizer = authorizer;
		this.repository = repository;
		this.usernameResolver = usernameResolver;
	}

	@Transactional(readOnly = true)
	public MediaLibraryPage list(String siteCode, Long actorId, MediaFilter filter, int page, int size) {
		Site site = authorizer.requireMember(siteCode, actorId);
		MediaAssetPage result = repository.findPage(site.id(), filter, page, size);
		Map<Long, String> usernames = usernameResolver.resolveAll(
				result.items().stream().map(MediaAsset::uploaderId).toList());
		List<MediaAssetView> views = result.items().stream()
				.map(asset -> MediaAssetView.of(asset, usernames.get(asset.uploaderId())))
				.toList();
		return new MediaLibraryPage(views, result.total());
	}
}
