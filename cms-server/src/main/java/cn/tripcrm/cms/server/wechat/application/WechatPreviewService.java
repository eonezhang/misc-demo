package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatPreviewCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatPreviewView;
import cn.tripcrm.cms.server.wechat.application.port.WechatContentAdapterPort;
import cn.tripcrm.cms.server.wechat.application.port.WechatMediaBytesPort;
import cn.tripcrm.cms.server.wechat.application.support.WechatArticleGuard;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;
import cn.tripcrm.cms.server.wechat.application.support.WechatPublicUrlProvider;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.value.WechatAdaptedContent;
import cn.tripcrm.cms.server.wechat.domain.value.WechatArticleSource;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/** 纯本地内容预览：不写库、不调用微信，让编辑在触发外部写之前先看到结果。 */
@Service
public class WechatPreviewService {

	private final WechatArticleGuard guard;
	private final WechatContentAdapterPort adapter;
	private final WechatPublicUrlProvider publicUrls;
	private final WechatMediaBytesPort mediaBytes;
	private final WechatViewAssembler views;

	public WechatPreviewService(WechatArticleGuard guard, WechatContentAdapterPort adapter,
			WechatPublicUrlProvider publicUrls, WechatMediaBytesPort mediaBytes, WechatViewAssembler views) {
		this.guard = guard;
		this.adapter = adapter;
		this.publicUrls = publicUrls;
		this.mediaBytes = mediaBytes;
		this.views = views;
	}

	@Transactional(readOnly = true)
	public WechatPreviewView preview(String siteCode, long actorId, long articleId,
			WechatPreviewCommand command) {
		WechatArticleGuard.WechatArticleContext context = guard.require(siteCode, actorId, articleId,
				command.expectedVersion(), Permission.WECHAT_SYNC);
		WechatArticleSource source = withCover(context.source(), command.coverMediaId(), context.site().id());
		source.requirePublishable();
		String author = context.account().authorOr("");
		WechatAdaptedContent adapted = adapter.adapt(source, author, publicUrls.baseUrl(context.site().id()));
		Map<Long, Long> sizes = new LinkedHashMap<>();
		for (var slot : adapted.images()) {
			mediaBytes.read(context.site().id(), slot.mediaId())
					.ifPresent(bytes -> sizes.put(slot.mediaId(), (long) bytes.bytes().length));
		}
		long coverBytes = mediaBytes.read(context.site().id(), source.coverMediaId())
				.map(bytes -> (long) bytes.bytes().length)
				.orElseThrow(() -> new BusinessException(WechatErrorCode.WECHAT_COVER_INVALID));
		return views.preview(source, author, adapted, source.coverMediaId(), null, coverBytes, sizes);
	}

	private WechatArticleSource withCover(WechatArticleSource source, Long override, Long siteId) {
		return override == null ? source : source.withCoverMediaId(override);
	}
}
