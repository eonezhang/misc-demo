package cn.tripcrm.cms.server.common.seed;

import cn.tripcrm.cms.server.article.application.write.ArticleAdministration;
import cn.tripcrm.cms.server.article.application.dto.ArticleCommand;
import cn.tripcrm.cms.server.article.application.write.ArticleReviewService;
import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.write.ArticleSubmissionService;
import cn.tripcrm.cms.server.media.application.MediaAddressFactory;
import cn.tripcrm.cms.server.media.application.MediaProperties;
import cn.tripcrm.cms.server.tag.application.TagAdministration;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.media.domain.MediaStorage;
import cn.tripcrm.cms.server.media.domain.MediaType;
import cn.tripcrm.cms.server.media.domain.ThumbnailGenerator;
import cn.tripcrm.cms.server.rbac.application.DefaultRoleInitialization;
import cn.tripcrm.cms.server.site.application.SiteAdministration;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigRepository;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import cn.tripcrm.cms.server.site.domain.SiteMembership;
import cn.tripcrm.cms.server.site.domain.SiteMembershipRepository;
import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.site.domain.SiteRole;
import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.staff.domain.StaffAccount;
import cn.tripcrm.cms.server.staff.domain.StaffAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * dev profile 的演示数据（工单 15）：一个超管（由 {@code SuperAdminBootstrap} 出生）、
 * 两个站点各两栏目五篇文章三标签，媒体文件落在本地存储根目录。
 *
 * <p>只在 {@code dev} profile 下由 {@link cn.tripcrm.cms.server.common.seed.DevDataSeedRunner}
 * 触发，生产与测试都不加载；测试各自携带最小前置，不依赖这里的任何一行。
 *
 * <p>重复启动是安全的：两个演示站点中任意一个已存在就整体跳过。文章创建、提审、认可全部
 * 调用真实应用服务，因此演示数据走的是与 HTTP 写路径同一套授权、校验与审核不变式，
 * 而不是在种子里复制一份发布流程。
 */
@Service
public class DevDataSeeder {

	private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

	private final SiteRepository sites;
	private final SiteAdministration siteAdministration;
	private final DefaultRoleInitialization defaultRoles;
	private final SiteConfigRepository configs;
	private final ColumnRepository columns;
	private final TagAdministration tagAdministration;
	private final MediaAssetRepository media;
	private final MediaStorage storage;
	private final ThumbnailGenerator thumbnails;
	private final MediaAddressFactory addresses;
	private final MediaProperties mediaProperties;
	private final StaffAccountRepository accounts;
	private final SiteMembershipRepository memberships;
	private final PasswordHasher passwordHasher;
	private final ArticleAdministration articleAdministration;
	private final ArticleSubmissionService articleSubmission;
	private final ArticleReviewService articleReview;
	private final Clock clock;

	public DevDataSeeder(SiteRepository sites, SiteAdministration siteAdministration, DefaultRoleInitialization defaultRoles,
			SiteConfigRepository configs, ColumnRepository columns,
			TagAdministration tagAdministration, MediaAssetRepository media, MediaStorage storage,
			ThumbnailGenerator thumbnails, MediaAddressFactory addresses, MediaProperties mediaProperties,
			StaffAccountRepository accounts, SiteMembershipRepository memberships,
			PasswordHasher passwordHasher, ArticleAdministration articleAdministration,
			ArticleSubmissionService articleSubmission, ArticleReviewService articleReview, Clock clock) {
		this.sites = sites;
		this.siteAdministration = siteAdministration;
		this.defaultRoles = defaultRoles;
		this.configs = configs;
		this.columns = columns;
		this.tagAdministration = tagAdministration;
		this.media = media;
		this.storage = storage;
		this.thumbnails = thumbnails;
		this.addresses = addresses;
		this.mediaProperties = mediaProperties;
		this.accounts = accounts;
		this.memberships = memberships;
		this.passwordHasher = passwordHasher;
		this.articleAdministration = articleAdministration;
		this.articleSubmission = articleSubmission;
		this.articleReview = articleReview;
		this.clock = clock;
	}

	@Transactional
	public SeedReport seed() {
		List<DevDemoCatalog.SiteDefinition> definitions = DevDemoCatalog.sites();
		if (definitions.stream().anyMatch(definition -> sites.findByCode(definition.code()).isPresent())) {
			log.debug("Demo content already exists; dev seeding does nothing on this start");
			return SeedReport.skipped();
		}

		Instant now = Instant.now(clock);
		StaffAccount editor = ensureAccount(DevDemoCatalog.EDITOR_USERNAME, now);
		StaffAccount auditor = ensureAccount(DevDemoCatalog.AUDITOR_USERNAME, now);

		int columnCount = 0;
		int articleCount = 0;
		int tagCount = 0;
		for (DevDemoCatalog.SiteDefinition definition : definitions) {
			Site site = siteAdministration.create(definition.code(), definition.name());
			writeConfig(site, definition, editor.id(), now);
			ensureMember(site, editor, SiteRole.EDITOR, now);
			ensureMember(site, auditor, SiteRole.AUDITOR, now);
			seedTags(site, definition, editor.id());

			Map<String, Column> columnByCode = seedColumns(site, definition, editor.id(), now);
			MediaAsset image = seedImage(site, editor.id(), definition.name(), now);
			for (DevDemoCatalog.ArticleDefinition article : definition.articles()) {
				seedArticle(site, editor, auditor, image.id(), article, columnByCode);
			}
			columnCount += definition.columns().size();
			articleCount += definition.articles().size();
			tagCount += definition.tags().size();
		}
		log.info("Seeded dev demo content: {} sites, {} columns, {} articles, {} tags",
				definitions.size(), columnCount, articleCount, tagCount);
		return new SeedReport(true, definitions.size(), columnCount, articleCount, tagCount);
	}

	private StaffAccount ensureAccount(String username, Instant now) {
		return accounts.findByUsername(username).orElseGet(() -> accounts.save(
				StaffAccount.withHashedPassword(username, passwordHasher.hash(DevDemoCatalog.PASSWORD), now)));
	}

	private void ensureMember(Site site, StaffAccount account, SiteRole role, Instant now) {
		memberships.findBySiteAndStaffAccount(site.id(), account.id()).orElseGet(() -> {
			SiteMembership member = memberships.save(SiteMembership.create(site.id(), account.id(), now));
			defaultRoles.initializeMember(site.id(), member.id(), role.name());
			return member;
		});
	}

	private void writeConfig(Site site, DevDemoCatalog.SiteDefinition definition, Long actorId, Instant now) {
		insert(site, SiteConfigKey.SITE_NAME, SiteConfigValue.text(definition.name()), actorId, now);
		insert(site, SiteConfigKey.TAGLINE, SiteConfigValue.text(definition.tagline()), actorId, now);
		insert(site, SiteConfigKey.TIMEZONE, SiteConfigValue.text("Asia/Shanghai"), actorId, now);
		insert(site, SiteConfigKey.MAX_TAGS_PER_ARTICLE, SiteConfigValue.wholeNumber(10), actorId, now);
		insert(site, SiteConfigKey.SUMMARY_MAX_LENGTH, SiteConfigValue.wholeNumber(500), actorId, now);
		insert(site, SiteConfigKey.MEDIA_ACCESS_PREFIX,
				SiteConfigValue.text(DevDemoCatalog.MEDIA_ACCESS_PREFIX), actorId, now);
		insert(site, SiteConfigKey.SITE_PUBLIC_BASE_URL,
				SiteConfigValue.text(definition.publicBaseUrl()), actorId, now);
	}

	private void insert(Site site, SiteConfigKey key, SiteConfigValue value, Long actorId, Instant now) {
		configs.insert(site.id(), SiteConfigItem.create(key, value, actorId, now));
	}

	private Map<String, Column> seedColumns(Site site, DevDemoCatalog.SiteDefinition definition,
			Long actorId, Instant now) {
		Map<String, Column> byCode = new LinkedHashMap<>();
		for (DevDemoCatalog.ColumnDefinition column : definition.columns()) {
			Column created = columns.insert(Column.create(site.id(), column.code(), column.name(), null, 0,
					actorId, now));
			byCode.put(created.code(), created);
		}
		return byCode;
	}

	private void seedTags(Site site, DevDemoCatalog.SiteDefinition definition, Long editorId) {
		for (String name : definition.tags()) {
			tagAdministration.resolveOrCreate(site.siteCode(), editorId, name);
		}
	}

	private MediaAsset seedImage(Site site, Long uploaderId, String label, Instant now) {
		MediaAddressFactory.MediaAddresses address = addresses.addresses(site.siteCode(), MediaType.JPG);
		byte[] original = sampleJpeg(label);
		long size = storage.write(address.original(), new ByteArrayInputStream(original), original.length);
		byte[] thumbnail = thumbnails.generateJpeg(new ByteArrayInputStream(original),
				mediaProperties.thumbnailLongEdge());
		storage.write(address.thumbnail(), new ByteArrayInputStream(thumbnail), thumbnail.length);
		return media.save(MediaAsset.create(site.id(), MediaType.JPG, label + ".jpg", address.original(),
				address.thumbnail(), size, uploaderId, now));
	}

	private void seedArticle(Site site, StaffAccount editor, StaffAccount auditor, long mediaId,
			DevDemoCatalog.ArticleDefinition definition, Map<String, Column> columnByCode) {
		Column column = Objects.requireNonNull(columnByCode.get(definition.columnCode()),
				() -> "unknown demo column " + definition.columnCode());
		String markdown = definition.bodyMarkdown().formatted(mediaId);
		ArticleCommand command = new ArticleCommand(null, definition.title(), definition.slug(),
				column.id(), definition.tags(), definition.summary(), markdown, mediaId, "FREE", null);

		ArticleSnapshot draft = articleAdministration.create(site.siteCode(), editor.id(), command);
		ArticleSnapshot submitted = articleSubmission.submit(site.siteCode(), editor.id(), draft.id(),
				draft.version(), "演示数据");
		articleReview.approve(site.siteCode(), auditor.id(), submitted.id(), submitted.version(), null);
	}

	private static byte[] sampleJpeg(String label) {
		BufferedImage image = new BufferedImage(1200, 800, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		try {
			graphics.setPaint(new GradientPaint(0, 0, new Color(32, 84, 147),
					1200, 800, new Color(238, 147, 84)));
			graphics.fillRect(0, 0, 1200, 800);
			graphics.setColor(Color.WHITE);
			graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 72));
			graphics.drawString(label, 80, 430);
		} finally {
			graphics.dispose();
		}
		try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			ImageIO.write(image, "jpg", out);
			return out.toByteArray();
		} catch (IOException failure) {
			throw new IllegalStateException("cannot render the demo image", failure);
		}
	}

	/** 本次是否真的写入，以及写入后的演示数据规模。 */
	public record SeedReport(boolean seeded, int sites, int columns, int articles, int tags) {

		public static SeedReport skipped() {
			return new SeedReport(false, 0, 0, 0, 0);
		}
	}
}
