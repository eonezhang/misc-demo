package cn.tripcrm.cms.server.application.seed;

import cn.tripcrm.cms.server.application.media.MediaAddressFactory;
import cn.tripcrm.cms.server.application.media.MediaProperties;
import cn.tripcrm.cms.server.domain.article.AccessPolicy;
import cn.tripcrm.cms.server.domain.article.Article;
import cn.tripcrm.cms.server.domain.article.ArticleBodyRenderer;
import cn.tripcrm.cms.server.domain.article.ArticleContent;
import cn.tripcrm.cms.server.domain.article.ArticleRepository;
import cn.tripcrm.cms.server.domain.article.LoadedArticle;
import cn.tripcrm.cms.server.domain.article.PublishedArticleRepository;
import cn.tripcrm.cms.server.domain.article.PublishedVersion;
import cn.tripcrm.cms.server.domain.article.RenderedBody;
import cn.tripcrm.cms.server.domain.article.ReviewConclusion;
import cn.tripcrm.cms.server.domain.article.ReviewRecord;
import cn.tripcrm.cms.server.domain.article.ReviewRecordRepository;
import cn.tripcrm.cms.server.domain.article.Revision;
import cn.tripcrm.cms.server.domain.article.SeoMetadata;
import cn.tripcrm.cms.server.domain.column.Column;
import cn.tripcrm.cms.server.domain.column.ColumnRepository;
import cn.tripcrm.cms.server.domain.media.MediaAsset;
import cn.tripcrm.cms.server.domain.media.MediaAssetRepository;
import cn.tripcrm.cms.server.domain.media.MediaStorage;
import cn.tripcrm.cms.server.domain.media.MediaType;
import cn.tripcrm.cms.server.domain.media.ThumbnailGenerator;
import cn.tripcrm.cms.server.domain.site.Site;
import cn.tripcrm.cms.server.domain.site.SiteConfigItem;
import cn.tripcrm.cms.server.domain.site.SiteConfigKey;
import cn.tripcrm.cms.server.domain.site.SiteConfigRepository;
import cn.tripcrm.cms.server.domain.site.SiteConfigValue;
import cn.tripcrm.cms.server.domain.site.SiteMembership;
import cn.tripcrm.cms.server.domain.site.SiteMembershipRepository;
import cn.tripcrm.cms.server.domain.site.SiteRepository;
import cn.tripcrm.cms.server.domain.site.SiteRole;
import cn.tripcrm.cms.server.domain.staff.PasswordHasher;
import cn.tripcrm.cms.server.domain.staff.PlatformRole;
import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import javax.imageio.ImageIO;

/**
 * dev profile 的演示数据（工单 15）：一个超管（由 {@code SuperAdminBootstrap} 出生）、
 * 两个站点各两栏目五篇文章三标签，媒体文件落在本地存储根目录。
 *
 * <p>只在 {@code dev} profile 下由 {@link cn.tripcrm.cms.server.infrastructure.startup.DevDataSeedRunner}
 * 触发，生产与测试都不加载；测试各自携带最小前置，不依赖这里的任何一行。
 *
 * <p>重复启动是安全的：两个演示站点中任意一个已存在就整体跳过。文章走与真实写路径相同的
 * 领域迁移（提交 → 认可 → 冻结线上版本），因此演示数据不会绕过审核不变式。
 */
@Service
public class DevDataSeeder {

	private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

	private final SiteRepository sites;
	private final SiteConfigRepository configs;
	private final ColumnRepository columns;
	private final TagRepository tagRepository;
	private final MediaAssetRepository media;
	private final MediaStorage storage;
	private final ThumbnailGenerator thumbnails;
	private final MediaAddressFactory addresses;
	private final MediaProperties mediaProperties;
	private final StaffAccountRepository accounts;
	private final SiteMembershipRepository memberships;
	private final PasswordHasher passwordHasher;
	private final ArticleRepository articles;
	private final PublishedArticleRepository publishedArticles;
	private final ReviewRecordRepository reviewRecords;
	private final ArticleBodyRenderer renderer;
	private final Clock clock;

	public DevDataSeeder(SiteRepository sites, SiteConfigRepository configs, ColumnRepository columns,
			TagRepository tagRepository, MediaAssetRepository media, MediaStorage storage,
			ThumbnailGenerator thumbnails, MediaAddressFactory addresses, MediaProperties mediaProperties,
			StaffAccountRepository accounts, SiteMembershipRepository memberships,
			PasswordHasher passwordHasher, ArticleRepository articles,
			PublishedArticleRepository publishedArticles, ReviewRecordRepository reviewRecords,
			ArticleBodyRenderer renderer, Clock clock) {
		this.sites = sites;
		this.configs = configs;
		this.columns = columns;
		this.tagRepository = tagRepository;
		this.media = media;
		this.storage = storage;
		this.thumbnails = thumbnails;
		this.addresses = addresses;
		this.mediaProperties = mediaProperties;
		this.accounts = accounts;
		this.memberships = memberships;
		this.passwordHasher = passwordHasher;
		this.articles = articles;
		this.publishedArticles = publishedArticles;
		this.reviewRecords = reviewRecords;
		this.renderer = renderer;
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
		StaffAccount editor = ensureAccount(DevDemoCatalog.EDITOR_USERNAME, null, now);
		StaffAccount auditor = ensureAccount(DevDemoCatalog.AUDITOR_USERNAME, null, now);

		int columnCount = 0;
		int articleCount = 0;
		int tagCount = 0;
		for (DevDemoCatalog.SiteDefinition definition : definitions) {
			Site site = sites.save(Site.create(definition.code(), definition.name(), now));
			writeConfig(site, definition, editor.id(), now);
			ensureMember(site, editor, SiteRole.EDITOR, now);
			ensureMember(site, auditor, SiteRole.AUDITOR, now);

			Map<String, Column> columnByCode = seedColumns(site, definition, editor.id(), now);
			Map<String, Tag> tagByName = seedTags(site, definition, editor.id(), now);
			MediaAsset image = seedImage(site, editor.id(), definition.name(), now);
			for (DevDemoCatalog.ArticleDefinition article : definition.articles()) {
				seedArticle(site, editor, auditor, image.id(), article, columnByCode, tagByName);
			}
			columnCount += definition.columns().size();
			articleCount += definition.articles().size();
			tagCount += definition.tags().size();
		}
		log.info("Seeded dev demo content: {} sites, {} columns, {} articles, {} tags",
				definitions.size(), columnCount, articleCount, tagCount);
		return new SeedReport(true, definitions.size(), columnCount, articleCount, tagCount);
	}

	private StaffAccount ensureAccount(String username, PlatformRole platformRole, Instant now) {
		return accounts.findByUsername(username).orElseGet(() -> accounts.save(
				platformRole == null
						? StaffAccount.withHashedPassword(username, passwordHasher.hash(DevDemoCatalog.PASSWORD), now)
						: StaffAccount.withHashedPassword(username, passwordHasher.hash(DevDemoCatalog.PASSWORD),
								platformRole, now)));
	}

	private void ensureMember(Site site, StaffAccount account, SiteRole role, Instant now) {
		memberships.findBySiteAndStaffAccount(site.id(), account.id()).orElseGet(
				() -> memberships.save(SiteMembership.create(site.id(), account.id(), role, now)));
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

	private Map<String, Tag> seedTags(Site site, DevDemoCatalog.SiteDefinition definition, Long actorId,
			Instant now) {
		Map<String, Tag> byName = new LinkedHashMap<>();
		for (String name : definition.tags()) {
			tagRepository.insertIfAbsent(Tag.create(site.id(), name, actorId, now));
			Tag stored = tagRepository.findByNormalizedName(site.id(), Tag.normalized(name))
					.orElseThrow(() -> new IllegalStateException("tag disappeared after insert: " + name));
			byName.put(stored.name(), stored);
		}
		return byName;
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
			DevDemoCatalog.ArticleDefinition definition, Map<String, Column> columnByCode,
			Map<String, Tag> tagByName) {
		Column column = Objects.requireNonNull(columnByCode.get(definition.columnCode()),
				() -> "unknown demo column " + definition.columnCode());
		Instant publishedAt = Instant.now(clock);
		String markdown = definition.bodyMarkdown().formatted(mediaId);
		RenderedBody rendered = renderer.render(markdown);
		ArticleContent content = new ArticleContent(definition.title(), definition.summary(), markdown,
				rendered.html(), mediaId, AccessPolicy.FREE, SeoMetadata.empty());

		Article article = Article.create(site.id(), definition.slug(), column.id(), editor.id(), publishedAt);
		Revision revision = Revision.create(site.id(), content, editor.id(), publishedAt);
		LoadedArticle inserted = articles.insert(article, revision);

		Article submitted = inserted.article().advanceVersion(inserted.article().version(),
				editor.id(), publishedAt);
		Revision inReview = inserted.revision().submit("演示数据", inserted.revision().version(),
				editor.id(), publishedAt);
		LoadedArticle afterSubmit = articles.transition(submitted, inReview, inserted.article().version());

		Article live = afterSubmit.article().publish(afterSubmit.article().version(), auditor.id(),
				publishedAt);
		Revision approved = afterSubmit.revision().approve(null, afterSubmit.revision().version(),
				auditor.id(), publishedAt);
		LoadedArticle saved = articles.transition(live, approved, afterSubmit.article().version());

		publishedArticles.publish(PublishedVersion.freeze(site.id(), saved.article().id(), approved.id(),
				approved.content(), publishedAt));
		reviewRecords.append(new ReviewRecord(null, site.id(), saved.article().id(), approved.id(),
				auditor.id(), ReviewConclusion.APPROVE, null, "演示数据", publishedAt));

		List<Long> tagIds = definition.tags().stream()
				.map(tagByName::get)
				.filter(Objects::nonNull)
				.map(Tag::id)
				.toList();
		tagRepository.replaceArticleTags(site.id(), saved.article().id(), tagIds);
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
