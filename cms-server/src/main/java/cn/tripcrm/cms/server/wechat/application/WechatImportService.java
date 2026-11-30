package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatImportCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemoteArticleView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemoteDetailView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemotePageView;
import cn.tripcrm.cms.server.wechat.application.port.WechatHtmlToMarkdownPort;
import cn.tripcrm.cms.server.wechat.application.support.WechatArticleGuard;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import cn.tripcrm.cms.server.wechat.domain.WechatImport;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatImportRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteArticle;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteArticleSummary;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemotePage;
import cn.tripcrm.cms.server.wechat.domain.value.WechatRemoteSource;
import cn.tripcrm.cms.server.wechat.domain.WechatSyncJob;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatSyncJobRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatSyncOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 入站导入的读列表与任务创建；真正的网络与写库在后台执行器中完成。 */
@Service
public class WechatImportService {

	private final WechatArticleGuard guard;
	private final WechatTokenService tokens;
	private final cn.tripcrm.cms.server.wechat.domain.port.WechatGateway gateway;
	private final WechatImportRepository imports;
	private final WechatSyncJobRepository jobs;
	private final WechatHtmlToMarkdownPort markdown;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatImportService(WechatArticleGuard guard, WechatTokenService tokens,
			cn.tripcrm.cms.server.wechat.domain.port.WechatGateway gateway, WechatImportRepository imports,
			WechatSyncJobRepository jobs, WechatHtmlToMarkdownPort markdown, WechatViewAssembler views,
			Clock clock) {
		this.guard = guard;
		this.tokens = tokens;
		this.gateway = gateway;
		this.imports = imports;
		this.jobs = jobs;
		this.markdown = markdown;
		this.views = views;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public WechatRemotePageView list(String siteCode, long actorId, WechatRemoteSource source,
			int page, int size) {
		WechatArticleGuard.WechatArticleContext context = guard.requireAccount(siteCode, actorId,
				Permission.WECHAT_IMPORT);
		WechatRemotePage remote = gateway.listRemote(tokens.token(context.credential()), source,
				page * size, size);
		List<WechatRemoteArticleView> items = new ArrayList<>();
		for (WechatRemoteArticleSummary item : remote.items()) {
			Optional<WechatImport> imported = imports.findBySource(context.site().id(), item.source(),
					item.sourceId());
			items.add(new WechatRemoteArticleView(item.source().name(), item.sourceId(), item.title(),
					item.author(), item.digest(), item.coverUrl(), item.updatedAt(), imported.isPresent(),
					imported.map(WechatImport::articleId).orElse(null), item.remoteUrl()));
		}
		return new WechatRemotePageView(items, remote.total(), page, size, remote.totalPages());
	}

	@Transactional(readOnly = true)
	public WechatRemoteDetailView detail(String siteCode, long actorId, WechatRemoteSource source,
			String sourceId) {
		WechatArticleGuard.WechatArticleContext context = guard.requireAccount(siteCode, actorId,
				Permission.WECHAT_IMPORT);
		WechatRemoteArticle remote = gateway.getRemoteArticle(tokens.token(context.credential()), source,
				sourceId);
		Optional<WechatImport> imported = imports.findBySource(context.site().id(), source, sourceId);
		return new WechatRemoteDetailView(remote.source().name(), remote.sourceId(), remote.title(),
				remote.author(), remote.digest(), markdown.toMarkdown(remote.contentHtml()),
				remote.contentSourceUrl(), remote.coverUrl(), remote.updatedAt(), imported.isPresent(),
				imported.map(WechatImport::articleId).orElse(null), remote.remoteUrl());
	}

	@Transactional
	public WechatJobView start(String siteCode, long actorId, WechatImportCommand command) {
		if (command.source() == null) {
			throw new BusinessException(WechatErrorCode.WECHAT_IMPORT_SOURCE_UNSUPPORTED);
		}
		WechatArticleGuard.WechatArticleContext context = guard.requireAccount(siteCode, actorId,
				Permission.WECHAT_IMPORT);
		// 导入会新建文章，因此同时要求真正的文章创建权限。
		guard.requireAccount(siteCode, actorId, Permission.ARTICLE_CREATE);
		WechatRemoteSource source = command.source();
		String sourceId = command.sourceId().strip();
		Optional<WechatImport> existing = imports.findBySource(context.site().id(), source, sourceId);
		if (existing.isPresent() && existing.get().articleId() != null) {
			throw new BusinessException(WechatErrorCode.WECHAT_ALREADY_IMPORTED,
					existing.get().articleId())
					.withProperty("articleId", existing.get().articleId());
		}
		String dedupeKey = "import:" + source.name() + ":" + sourceId;
		guard.requireNoActiveJob(dedupeKey);
		Instant now = Instant.now(clock);
		String slug = command.slug() == null || command.slug().isBlank() ? generatedSlug(sourceId)
				: command.slug().strip();
		WechatImport record = imports.save(new WechatImport(null, context.site().id(), source, sourceId,
				dedupeKey, null, null, slug, command.columnId(), command.tagNames(), actorId, now));
		WechatSyncJob job = WechatSyncJob.create(context.site().id(), 0L,
				WechatSyncOperation.IMPORT_ARTICLE, record.dedupeKey(), actorId, now);
		return views.job(jobs.create(job));
	}

	private static String generatedSlug(String sourceId) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(sourceId.getBytes(StandardCharsets.UTF_8));
			StringBuilder out = new StringBuilder("wx-");
			for (int index = 0; index < 6; index++) {
				out.append(String.format("%02x", digest[index] & 0xFF));
			}
			return out.toString();
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("SHA-256 unavailable", impossible);
		}
	}
}
