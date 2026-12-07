package cn.tripcrm.cms.server.common.seed;

import cn.tripcrm.cms.server.article.application.write.ArticleAdministration;
import cn.tripcrm.cms.server.article.application.dto.ArticleCommand;
import cn.tripcrm.cms.server.article.application.write.ArticlePublicationService;
import cn.tripcrm.cms.server.article.application.write.ArticleReviewService;
import cn.tripcrm.cms.server.article.application.dto.ArticleSnapshot;
import cn.tripcrm.cms.server.article.application.write.ArticleSubmissionService;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.homepage.application.HomepageLayoutAdministration;
import cn.tripcrm.cms.server.homepage.application.HomepageLayoutCommand;
import cn.tripcrm.cms.server.media.application.MediaAddressFactory;
import cn.tripcrm.cms.server.media.application.MediaProperties;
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
import cn.tripcrm.cms.server.tag.application.TagAdministration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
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
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 针对前端 Web UI（admin-ui 与 frontend-ui）全功能演练的丰富 Mock 数据。
 * 包含四角色账号、人文生活站点「花田日和」（huatian）、两层栏目树、多张真实媒体、
 * 覆盖全部文章生命周期状态（已上线免费、已上线需订阅、待审核、草稿、打回、预约发布、撤回）
 * 以及完整的首页版式编排。
 */
@Service
@Profile("dev")
public class DevShowcaseDataSeeder {

	private static final Logger log = LoggerFactory.getLogger(DevShowcaseDataSeeder.class);

	public static final String ADMIN_USERNAME = "demo-admin";
	public static final String SITE_CODE = "huatian";
	public static final String SITE_NAME = "花田日和";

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
	private final ArticlePublicationService articlePublication;
	private final HomepageLayoutAdministration homepageLayouts;
	private final Clock clock;

	public DevShowcaseDataSeeder(SiteRepository sites, SiteAdministration siteAdministration, DefaultRoleInitialization defaultRoles,
			SiteConfigRepository configs, ColumnRepository columns,
			TagAdministration tagAdministration, MediaAssetRepository media, MediaStorage storage,
			ThumbnailGenerator thumbnails, MediaAddressFactory addresses, MediaProperties mediaProperties,
			StaffAccountRepository accounts, SiteMembershipRepository memberships,
			PasswordHasher passwordHasher, ArticleAdministration articleAdministration,
			ArticleSubmissionService articleSubmission, ArticleReviewService articleReview,
			ArticlePublicationService articlePublication,
			HomepageLayoutAdministration homepageLayouts, Clock clock) {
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
		this.articlePublication = articlePublication;
		this.homepageLayouts = homepageLayouts;
		this.clock = clock;
	}

	@Transactional
	public void seed() {
		Instant now = Instant.now(clock);
		StaffAccount admin = ensureAccount(ADMIN_USERNAME, now);
		StaffAccount editor = ensureAccount(DevDemoCatalog.EDITOR_USERNAME, now);
		StaffAccount auditor = ensureAccount(DevDemoCatalog.AUDITOR_USERNAME, now);

		// 为已有的 demo-news 与 demo-travel 站点补齐 ADMIN 成员
		sites.findByCode("demo-news").ifPresent(site -> ensureMember(site, admin, SiteRole.ADMIN, now));
		sites.findByCode("demo-travel").ifPresent(site -> ensureMember(site, admin, SiteRole.ADMIN, now));

		if (sites.findByCode(SITE_CODE).isPresent()) {
			log.debug("Showcase site 'huatian' already exists; skipping showcase seeding");
			return;
		}

		Site site = siteAdministration.create(SITE_CODE, SITE_NAME);
		writeConfigs(site, admin.id(), now);

		ensureMember(site, admin, SiteRole.ADMIN, now);
		ensureMember(site, editor, SiteRole.EDITOR, now);
		ensureMember(site, auditor, SiteRole.AUDITOR, now);

		seedTags(site, editor.id());
		Map<String, Column> columnByCode = seedColumns(site, admin.id(), now);
		List<MediaAsset> sampleImages = seedImages(site, editor.id(), now);

		seedArticlesAndLayout(site, admin, editor, auditor, columnByCode, sampleImages, now);
		seedLayoutForExistingDemoSites(admin.id());
		log.info("Successfully seeded rich showcase data for 'huatian' site!");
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

	private void writeConfigs(Site site, Long actorId, Instant now) {
		insert(site, SiteConfigKey.SITE_NAME, SiteConfigValue.text(SITE_NAME), actorId, now);
		insert(site, SiteConfigKey.TAGLINE, SiteConfigValue.text("用心记录每一天，让好内容从容发生"), actorId, now);
		insert(site, SiteConfigKey.TIMEZONE, SiteConfigValue.text("Asia/Shanghai"), actorId, now);
		insert(site, SiteConfigKey.MAX_TAGS_PER_ARTICLE, SiteConfigValue.wholeNumber(10), actorId, now);
		insert(site, SiteConfigKey.SUMMARY_MAX_LENGTH, SiteConfigValue.wholeNumber(500), actorId, now);
		insert(site, SiteConfigKey.MEDIA_ACCESS_PREFIX, SiteConfigValue.text(DevDemoCatalog.MEDIA_ACCESS_PREFIX), actorId, now);
		insert(site, SiteConfigKey.SITE_PUBLIC_BASE_URL, SiteConfigValue.text("https://huatian.example.test"), actorId, now);
		insert(site, SiteConfigKey.FOOTER_TEXT, SiteConfigValue.text("© 2026 花田日和 · 珍惜生活中的每一刻"), actorId, now);
		insert(site, SiteConfigKey.ICP_NUMBER, SiteConfigValue.text("京ICP备20260001号-1"), actorId, now);
		insert(site, SiteConfigKey.CONTACT_EMAIL, SiteConfigValue.text("contact@huatian.example.test"), actorId, now);
		insert(site, SiteConfigKey.DEFAULT_KEYWORDS, SiteConfigValue.textList(List.of("生活", "花园", "慢生活", "美食", "日记")), actorId, now);
	}

	private void insert(Site site, SiteConfigKey key, SiteConfigValue value, Long actorId, Instant now) {
		configs.insert(site.id(), SiteConfigItem.create(key, value, actorId, now));
	}

	private void seedTags(Site site, Long editorId) {
		List<String> tags = List.of("花园时光", "慢生活", "美食与餐桌", "阳台种植", "静心时刻", "漫游之地", "春日特刊", "随笔");
		for (String tag : tags) {
			tagAdministration.resolveOrCreate(site.siteCode(), editorId, tag);
		}
	}

	private Map<String, Column> seedColumns(Site site, Long adminId, Instant now) {
		Map<String, Column> byCode = new LinkedHashMap<>();

		Column garden = columns.insert(Column.create(site.id(), "garden", "花园时光", null, 1, adminId, now));
		byCode.put("garden", garden);
		Column balcony = columns.insert(Column.create(site.id(), "balcony", "阳台种植", garden, 1, adminId, now));
		byCode.put("balcony", balcony);
		Column seasons = columns.insert(Column.create(site.id(), "seasons", "四季花事", garden, 2, adminId, now));
		byCode.put("seasons", seasons);

		Column slowLife = columns.insert(Column.create(site.id(), "slow-life", "慢生活", null, 2, adminId, now));
		byCode.put("slow-life", slowLife);
		Column morning = columns.insert(Column.create(site.id(), "morning", "晨间日常", slowLife, 1, adminId, now));
		byCode.put("morning", morning);
		Column mindful = columns.insert(Column.create(site.id(), "mindful", "静心时刻", slowLife, 2, adminId, now));
		byCode.put("mindful", mindful);

		Column table = columns.insert(Column.create(site.id(), "table", "美食与餐桌", null, 3, adminId, now));
		byCode.put("table", table);
		Column wander = columns.insert(Column.create(site.id(), "wander", "漫游之地", null, 4, adminId, now));
		byCode.put("wander", wander);

		return byCode;
	}

	private List<MediaAsset> seedImages(Site site, Long editorId, Instant now) {
		List<MediaAsset> list = new ArrayList<>();
		list.add(createSampleImage(site, editorId, "春日花园-封面", new Color(46, 80, 58), new Color(135, 162, 125), now));
		list.add(createSampleImage(site, editorId, "花束与晨光", new Color(189, 130, 109), new Color(243, 222, 206), now));
		list.add(createSampleImage(site, editorId, "春日早餐", new Color(197, 139, 87), new Color(246, 235, 219), now));
		list.add(createSampleImage(site, editorId, "山间晨雾", new Color(60, 97, 85), new Color(180, 205, 195), now));
		list.add(createSampleImage(site, editorId, "阳台绿植", new Color(57, 94, 71), new Color(210, 228, 208), now));
		list.add(createSampleImage(site, editorId, "咖啡美学", new Color(92, 64, 51), new Color(193, 154, 107), now));
		return list;
	}

	private MediaAsset createSampleImage(Site site, Long uploaderId, String label, Color c1, Color c2, Instant now) {
		MediaAddressFactory.MediaAddresses address = addresses.addresses(site.siteCode(), MediaType.JPG);
		byte[] original = renderGradientImage(label, c1, c2);
		long size = storage.write(address.original(), new ByteArrayInputStream(original), original.length);
		byte[] thumbnail = thumbnails.generateJpeg(new ByteArrayInputStream(original), mediaProperties.thumbnailLongEdge());
		storage.write(address.thumbnail(), new ByteArrayInputStream(thumbnail), thumbnail.length);
		return media.save(MediaAsset.create(site.id(), MediaType.JPG, label + ".jpg", address.original(),
				address.thumbnail(), size, uploaderId, now));
	}

	private static byte[] renderGradientImage(String label, Color c1, Color c2) {
		BufferedImage image = new BufferedImage(1200, 800, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		try {
			g.setPaint(new GradientPaint(0, 0, c1, 1200, 800, c2));
			g.fillRect(0, 0, 1200, 800);
			g.setColor(Color.WHITE);
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 54));
			g.drawString("花田日和 · " + label, 80, 420);
		} finally {
			g.dispose();
		}
		try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			ImageIO.write(image, "jpg", out);
			return out.toByteArray();
		} catch (IOException ex) {
			throw new IllegalStateException("Failed to render image", ex);
		}
	}

	private void seedArticlesAndLayout(Site site, StaffAccount admin, StaffAccount editor, StaffAccount auditor,
			Map<String, Column> cols, List<MediaAsset> images, Instant now) {
		Long img1 = images.get(0).id();
		Long img2 = images.get(1).id();
		Long img3 = images.get(2).id();
		Long img4 = images.get(3).id();
		Long img5 = images.get(4).id();
		Long img6 = images.get(5).id();

		// 1. 已上线免费文章 1 (Banner 候选)
		ArticleSnapshot art1 = publishArticle(site, editor, auditor, new ArticleCommand(null,
				"小小花园，大大欢喜", "small-garden", cols.get("balcony").id(),
				List.of("花园时光", "阳台种植"),
				"无论住在哪里，都能为绿意留出一方天地。从阳台的一角到窗台的微型盆栽，记录属于自己的自然生机与从容节奏。",
				"""
				# 小小花园，大大欢喜

				无论住在哪里，都能为绿意留出一方天地。

				![春日花园](media://%d)

				生活在城市中，我们常常渴望与自然贴近。其实只需要一米阳光、几个陶盆，就能在阳台种下春天的期盼。

				## 适合阳台的三种植物

				- **迷迭香**：耐旱喜阳，微风拂过便有淡淡清香。
				- **薄荷**：生命力旺盛，泡茶或佐餐皆宜。
				- **天竺葵**：花期漫长，给窗台添一抹明艳的暖色。

				> “用心打理植物的过程，也是在整理自己的内心。”
				""".formatted(img1),
				img1, "FREE", null));

		// 2. 已上线免费文章 2
		ArticleSnapshot art2 = publishArticle(site, editor, auditor, new ArticleCommand(null,
				"慢下来的美好，是给自己的礼物", "slow-living-gift", cols.get("mindful").id(),
				List.of("慢生活", "静心时刻"),
				"温柔提醒自己，为重要的时刻留一些空间。停下匆忙的步履，聆听窗外的鸟鸣与初晨的微风，在平淡中发现诗意。",
				"""
				# 慢下来的美好，是给自己的礼物

				温柔提醒自己，为重要的时刻留一些空间。

				![花束与晨光](media://%d)

				快节奏的生活中，我们习惯了赶路，却常常忽略了身边的细微风景。

				不妨试着在周末早晨关掉闹钟，为自己煮一杯咖啡，坐看光影在桌面上缓缓移动。慢下来，并不是停滞不前，而是为了走得更轻盈。
				""".formatted(img2),
				img2, "FREE", null));

		// 3. 已上线免费文章 3
		ArticleSnapshot art3 = publishArticle(site, editor, auditor, new ArticleCommand(null,
				"从一顿春日早餐开始，慢慢醒来", "spring-breakfast", cols.get("morning").id(),
				List.of("美食与餐桌", "慢生活"),
				"用应季食材和简单的美味，点亮平凡的一天。自制麦片酸奶杯与现烤吐司，唤醒清晨的惬意感官体验。",
				"""
				# 从一顿春日早餐开始，慢慢醒来

				用应季食材和简单的美味，点亮平凡的一天。

				![春日早餐](media://%d)

				当第一缕阳光照进厨房，平底锅里滋滋作响的煎蛋就是清晨最悦耳的交响曲。
				搭配几颗新鲜草莓与温热的红茶，让身心从容地迎接新的一天。
				""".formatted(img3),
				img3, "FREE", null));

		// 4. 已上线免费文章 4
		ArticleSnapshot art4 = publishArticle(site, editor, auditor, new ArticleCommand(null,
				"去有花的地方，赴一场春日之约", "flower-destination", cols.get("wander").id(),
				List.of("漫游之地", "春日特刊"),
				"沿着乡间小路，寻找那些被春天唤醒的风景。金黄的油菜花田与落樱纷飞的小径，皆是人间值得的温柔景致。",
				"""
				# 去有花的地方，赴一场春日之约

				沿着乡间小路，寻找那些被春天唤醒的风景。

				![山间晨雾](media://%d)

				春风拂过山岗，万物都在悄悄苏醒。带上一台轻便的相机，漫步在少有人打扰的林间小道，记录大自然慷慨的馈赠。
				""".formatted(img4),
				img4, "FREE", null));

		// 5. 已上线免费文章 5
		publishArticle(site, editor, auditor, new ArticleCommand(null,
				"室内绿植养护笔记：把日子过成喜欢的样子", "greenery-at-home", cols.get("balcony").id(),
				List.of("花园时光", "阳台种植"),
				"挑选适合室内生长的绿植，让家充满生机与清爽呼吸。龟背竹、琴叶榕与绿萝的日常养护与光温小窍门。",
				"""
				# 室内绿植养护笔记

				挑选适合室内生长的绿植，让家充满生机与清爽呼吸。

				![阳台绿植](media://%d)

				植物不需要太多复杂的照顾，适宜的散射光、见干见湿的浇水原则，就能让它们常年青翠。
				""".formatted(img5),
				img5, "FREE", null));

		// 已发布文章下一版演示：草稿、待审核与预约更新分别可在后台查看。
		seedPublishedRevisionScenarios(site, editor, auditor, cols, images, art2, art3, art4, now);

		// 6. 已上线【受保护需订阅】文章 1 (Paywall 验证)
		publishArticle(site, editor, auditor, new ArticleCommand(null,
				"【会员专享】手冲咖啡的隐秘风味与慢享美学", "special-hand-drip-coffee", cols.get("table").id(),
				List.of("美食与餐桌", "慢生活"),
				"从水温、研磨刻度到萃取曲线，拆解浅烘焙埃塞俄比亚耶加雪菲的柑橘花香。带你体会从豆到杯的精细仪式感。（本文包含详尽冲煮参数表与视频萃取演示）",
				"""
				# 手冲咖啡的隐秘风味与慢享美学

				![咖啡美学](media://%d)

				这是一篇会员专享的深度图文内容。在没有订阅权限的情况下，站点前台仅能阅读到摘要部分，正文将被严格遮蔽。

				## 冲煮核心参数表

				| 参数 | 推荐值 |
				| :--- | :--- |
				| 水温 | 91℃ - 93℃ |
				| 粉水比 | 1:15 |
				| 萃取总时间 | 2分15秒 |
				| 注水手法 | 三段式顺时针注水 |

				享受一杯风味纯正的手冲咖啡，不仅是对味蕾的犒劳，更是属于内心的沉静仪式。
				""".formatted(img6),
				img6, "SUBSCRIBED", null));

		// 7. 已上线【受保护需订阅】文章 2
		publishArticle(site, editor, auditor, new ArticleCommand(null,
				"【深度专栏】二十四节气庭院园艺设计手册", "twenty-four-solar-garden", cols.get("seasons").id(),
				List.of("花园时光"),
				"依循自然时序打理庭院植物，从惊蛰分株到霜降修剪的完整四季日历。独家收录十套高耐候宿根花境搭配公式。（订阅花田日和年鉴即可解锁全文）",
				"""
				# 二十四节气庭院园艺设计手册

				依循天时，顺应草木天性。

				春分播种、夏至遮阴、秋分施肥、大雪修剪。每一季的花园都有它独特的韵味与节律。
				""".formatted(img1),
				img1, "SUBSCRIBED", null));

		// 8. 待审核文章 (IN_REVIEW) 1
		ArticleSnapshot snap8 = articleAdministration.create(site.siteCode(), editor.id(), new ArticleCommand(null,
				"阳台多肉植物换季养护与防徒长方案", "terrace-succulents-care", cols.get("balcony").id(),
				List.of("阳台种植"),
				"换季温差大、日照变化时的关键养水与控光技巧，帮助多肉株型紧凑、叶片饱满色彩出众。",
				"""
				# 阳台多肉植物换季养护与防徒长方案

				换季时节多肉最容易徒长。本篇分享如何通过合理的断水与控光，让肉肉顺利出状态。
				""",
				img5, "FREE", null));
		articleSubmission.submit(site.siteCode(), editor.id(), snap8.id(), snap8.version(),
				"已补充换季通风与控水对照表，请审核");

		// 9. 待审核文章 (IN_REVIEW) 2
		ArticleSnapshot snap9 = articleAdministration.create(site.siteCode(), editor.id(), new ArticleCommand(null,
				"周末农夫市集采买指南：如何挑选最新鲜的春鲜", "weekend-farmers-market", cols.get("morning").id(),
				List.of("慢生活", "美食与餐桌"),
				"清晨探访近郊农夫市集，与种植者面对面交流，探寻泥土清香与应季春笋、香椿的挑选手册。",
				"""
				# 周末农夫市集采买指南

				逛市集是感受生活热气腾腾最直接的方式。
				""",
				img3, "FREE", null));
		articleSubmission.submit(site.siteCode(), editor.id(), snap9.id(), snap9.version(), "初稿送审，期待反馈");

		// 10. 草稿文章 (DRAFT)
		articleAdministration.create(site.siteCode(), editor.id(), new ArticleCommand(null,
				"雨天阅读清单：给心灵一片温柔栖息地", "rainy-day-cozy-reading", cols.get("mindful").id(),
				List.of("静心时刻"),
				"当窗外下起绵绵春雨，点上一盏温光台灯，配一本散文集。五本适合阴雨天细读的人文温情书籍推荐。",
				"""
				# 雨天阅读清单

				雨滴敲打玻璃的声音，是最天然的白噪音。在这样的午后读一本好书，时光慢得让人心安。
				""",
				img2, "FREE", null));

		// 11. 草稿文章 (带提审警告，缺摘要)
		articleAdministration.create(site.siteCode(), editor.id(), new ArticleCommand(null,
				"未命名的漫游灵感草记（未完成）", "unnamed-wander-notes", cols.get("wander").id(),
				List.of("随笔"),
				"",
				"# 未整理的零散记录\n\n- 周六路过的老茶馆\n- 街角那棵盛开的白玉兰",
				null, "FREE", null));

		// 12. 被打回文章 (REJECTED)
		ArticleSnapshot snap12 = articleAdministration.create(site.siteCode(), editor.id(), new ArticleCommand(null,
				"春日户外野餐装备精简搭配指南", "outdoor-picnic-guide", cols.get("wander").id(),
				List.of("漫游之地"),
				"轻装出门也能享受精致野餐时光，餐具、保温包与防潮垫的极简挑选准则。",
				"""
				# 春日户外野餐装备精简搭配指南

				去野餐不必带上大包小包，几样核心装备即可搞定。
				""",
				img4, "FREE", null));
		ArticleSnapshot sub12 = articleSubmission.submit(site.siteCode(), editor.id(), snap12.id(), snap12.version(), "提交审核");
		articleReview.reject(site.siteCode(), auditor.id(), sub12.id(), sub12.version(),
				"正文图片分辨率过低，且缺少垃圾分类与户外防火提示，请补充后重新提审。");

		// 13. 预约发布文章 (APPROVED with future publishAt)
		ArticleSnapshot snap13 = articleAdministration.create(site.siteCode(), editor.id(), new ArticleCommand(null,
				"初夏微风：下一季度的庭院色彩展望与绣球花期预告", "early-summer-preview", cols.get("seasons").id(),
				List.of("春日特刊", "花园时光"),
				"当春花渐歇，无尽夏绣球已悄然孕育花苞。提前为初夏的院落调色，让蓝紫色花海在六月如期盛开。",
				"""
				# 初夏微风：下一季度的庭院色彩展望

				绣球花的季节即将到来。
				""",
				img1, "FREE", null));
		ArticleSnapshot sub13 = articleSubmission.submit(site.siteCode(), editor.id(), snap13.id(), snap13.version(), "送审初夏排期稿件");
		articleReview.approve(site.siteCode(), auditor.id(), sub13.id(), sub13.version(), now.plus(Duration.ofDays(14)));

		// 14. 已撤回文章 (WITHDRAWN)
		ArticleSnapshot snap14 = publishArticle(site, editor, auditor, new ArticleCommand(null,
				"2026 花田春日花艺生活展活动预告（已归档）", "archived-spring-expo", cols.get("wander").id(),
				List.of("漫游之地"),
				"花艺生活展圆满闭幕，感谢每一位朋友的到来与支持。期待秋季展览再次相聚。",
				"""
				# 花艺生活展回顾

				感谢所有参与者，活动已圆满闭幕。
				""",
				img2, "FREE", null));
		articlePublication.withdraw(site.siteCode(), admin.id(), snap14.id(), snap14.version(), "展览活动已结束，内容按期下线归档");

		// 编排首页版式
		HomepageLayoutCommand layoutCmd = new HomepageLayoutCommand(0L, List.of(
				new HomepageLayoutCommand.ModuleCommand("FEATURED", 3, null, null, List.of(
						new HomepageLayoutCommand.ArticleCommand(art1.id(), true),
						new HomepageLayoutCommand.ArticleCommand(art2.id(), false),
						new HomepageLayoutCommand.ArticleCommand(art3.id(), false)
				)),
				new HomepageLayoutCommand.ModuleCommand("LATEST", 6, null, null, null),
				new HomepageLayoutCommand.ModuleCommand("COLUMN", 4, "garden", true, null),
				new HomepageLayoutCommand.ModuleCommand("COLUMN", 4, "slow-life", true, null)
		));
		homepageLayouts.update(site.siteCode(), admin.id(), layoutCmd);
	}

	private void seedPublishedRevisionScenarios(Site site, StaffAccount editor, StaffAccount auditor,
			Map<String, Column> cols, List<MediaAsset> images, ArticleSnapshot draftArticle,
			ArticleSnapshot reviewArticle, ArticleSnapshot scheduledArticle, Instant now) {
		ArticleSnapshot draftUpdate = articleAdministration.update(site.siteCode(), editor.id(), draftArticle.id(),
				new ArticleCommand(draftArticle.version(), "慢下来的美好，是给自己的礼物（编辑中）",
						draftArticle.slug(), cols.get("mindful").id(), List.of("慢生活", "静心时刻"),
					"这是已发布文章的下一版摘要，读者暂时仍看到旧版本。",
					"# 慢下来的美好\n\n这是尚未提审的更新版本。\n\n![花束与晨光](media://%d)".formatted(images.get(1).id()),
					images.get(1).id(), "FREE", null));
		log.debug("Seeded published article draft update {} at revision version {}", draftUpdate.id(),
				draftUpdate.version());

		ArticleSnapshot reviewUpdate = articleAdministration.update(site.siteCode(), editor.id(), reviewArticle.id(),
				new ArticleCommand(reviewArticle.version(), "从一顿春日早餐开始，慢慢醒来（待审核修订）",
					reviewArticle.slug(), cols.get("morning").id(), List.of("美食与餐桌", "慢生活"),
					"已发布文章的待审核修订，线上内容保持不变。",
					"# 春日早餐修订\n\n新增季节食材搭配说明。\n\n![春日早餐](media://%d)".formatted(images.get(2).id()),
					images.get(2).id(), "FREE", null));
		articleSubmission.submit(site.siteCode(), editor.id(), reviewUpdate.id(), reviewUpdate.version(),
				"补充季节食材搭配与早餐流程");

		ArticleSnapshot scheduledUpdate = articleAdministration.update(site.siteCode(), editor.id(), scheduledArticle.id(),
				new ArticleCommand(scheduledArticle.version(), "去有花的地方，赴一场春日之约（预约更新）",
					scheduledArticle.slug(), cols.get("wander").id(), List.of("漫游之地", "春日特刊"),
					"已审核但尚未生效的预约更新，便于演示取消预约。",
					"# 春日之约更新\n\n这份内容将在预约时间到达后整体替换线上版本。\n\n![山间晨雾](media://%d)".formatted(images.get(3).id()),
					images.get(3).id(), "FREE", null));
		ArticleSnapshot scheduledSubmission = articleSubmission.submit(site.siteCode(), editor.id(), scheduledUpdate.id(),
				scheduledUpdate.version(), "更新路线细节并预约发布");
		articleReview.approve(site.siteCode(), auditor.id(), scheduledSubmission.id(), scheduledSubmission.version(),
				now.plus(Duration.ofDays(7)));
	}
	private ArticleSnapshot publishArticle(Site site, StaffAccount editor, StaffAccount auditor, ArticleCommand cmd) {
		ArticleSnapshot draft = articleAdministration.create(site.siteCode(), editor.id(), cmd);
		ArticleSnapshot submitted = articleSubmission.submit(site.siteCode(), editor.id(), draft.id(), draft.version(), "演示种子内容");
		return articleReview.approve(site.siteCode(), auditor.id(), submitted.id(), submitted.version(), null);
	}
	private void seedLayoutForExistingDemoSites(Long adminId) {
		seedInitialHomepageLayout(adminId, "demo-news", "headlines", "features");
		seedInitialHomepageLayout(adminId, "demo-travel", "destinations", "tips");
	}

	private void seedInitialHomepageLayout(Long adminId, String siteCode, String firstColumn, String secondColumn) {
		sites.findByCode(siteCode).ifPresent(site -> {
			try {
				HomepageLayoutCommand cmd = new HomepageLayoutCommand(0L, List.of(
						new HomepageLayoutCommand.ModuleCommand("LATEST", 5, null, null, null),
						new HomepageLayoutCommand.ModuleCommand("COLUMN", 3, firstColumn, false, null),
						new HomepageLayoutCommand.ModuleCommand("COLUMN", 3, secondColumn, false, null)
				));
				homepageLayouts.update(site.siteCode(), adminId, cmd);
			} catch (Exception _) {
				// 版式已存在则忽略
			}
		});
	}
}
