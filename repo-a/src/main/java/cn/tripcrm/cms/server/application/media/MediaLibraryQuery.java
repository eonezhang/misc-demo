package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.application.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.domain.media.MediaAsset;
import cn.tripcrm.cms.server.domain.media.MediaAssetPage;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.media.MediaFilter;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 媒体库检索（工单 07）。读只要求"是本站成员"——后台所有账号共享同一媒体库、不按人隔离；
 * uploaderId 只作留痕筛选，不作为可见性边界。非成员统一 404。
 */
@Service
public class MediaLibraryQuery {

	private final SiteContextAuthorizer authorizer;
	private final MediaAssetRepository repository;
	private final StaffAccountRepository accounts;

	public MediaLibraryQuery(SiteContextAuthorizer authorizer,
			MediaAssetRepository repository, StaffAccountRepository accounts) {
		this.authorizer = authorizer;
		this.repository = repository;
		this.accounts = accounts;
	}

	@Transactional(readOnly = true)
	public MediaLibraryPage list(String siteCode, Long actorId, MediaFilter filter, int page, int size) {
		Site site = authorizer.requireMember(siteCode, actorId);
		MediaAssetPage result = repository.findPage(site.id(), filter, page, size);
		Map<Long, String> usernames = usernamesOf(result.items());
		List<MediaAssetView> views = result.items().stream()
				.map(asset -> MediaAssetView.of(asset, usernames.get(asset.uploaderId())))
				.toList();
		return new MediaLibraryPage(views, result.total());
	}

	private Map<Long, String> usernamesOf(List<MediaAsset> assets) {
		return accounts.findAllById(assets.stream().map(MediaAsset::uploaderId).distinct().toList()).stream()
				.collect(Collectors.toMap(StaffAccount::id, StaffAccount::username, (first, second) -> first));
	}
}
