package cn.tripcrm.cms.server.application.seed;

import java.util.List;

/**
 * dev 演示数据的目录：两个站点各两栏目、五篇文章、三个标签。
 *
 * <p>只描述"演示什么"，不碰持久化。正文模板里的 {@code %d} 由 seeder 替换成该站点的媒体 id，
 * 因此正文里的图片始终以 {@code media://} 占位入库（ADR-0005），而不是写死本机地址。
 */
final class DevDemoCatalog {

	static final String EDITOR_USERNAME = "demo-editor";
	static final String AUDITOR_USERNAME = "demo-auditor";
	/** 仅 dev 演示账号使用；生产档不加载种子，也不会创建这些账号。 */
	static final String PASSWORD = "DevDemoPassword123";

	/**
	 * 站点配置校验要求媒体前缀必须是 https（SiteConfigKey），而 dev nginx 监听的是
	 * http://localhost:8081。演示数据因此按契约给出 https 前缀，本地冒烟可直接访问
	 * http://localhost:8081/{相对地址} 验证文件确实落在共享目录；这是 ADR-0005 记录的已知限制，
	 * 不在种子里伪造一个绕过校验的 http 配置。
	 */
	static final String MEDIA_ACCESS_PREFIX = "https://localhost:8081/uploads";

	private DevDemoCatalog() {
	}

	static List<SiteDefinition> sites() {
		return List.of(news(), travel());
	}

	private static SiteDefinition news() {
		return new SiteDefinition("demo-news", "城市观察", "每天给你一座城市的切面",
				"https://demo-news.example.test",
				List.of(new ColumnDefinition("headlines", "头条"),
						new ColumnDefinition("features", "特写")),
				List.of("时事", "城市", "生活"),
				List.of(
						new ArticleDefinition("morning-brief", "晨间简报", "今天值得留意的三件事",
								"headlines", List.of("时事"),
								"""
								# 晨间简报

								这是演示站点的第一篇内容。图片以媒体占位保存，读取时才拼出地址。

								![晨间城市](media://%d)

								## 今天的三件事

								- 公共交通早高峰恢复
								- 城市图书馆延长开放时间
								- 周末市集改到河畔
								"""),
						new ArticleDefinition("city-walk", "城市漫步指南", "从旧车站走到河岸的半天路线",
								"features", List.of("城市", "生活"),
								"""
								# 城市漫步指南

								路线从旧车站开始，沿老街向西，最后在河岸收尾。

								> 走路是认识一座城市最慢也最可靠的方式。

								1. 旧车站
								2. 面粉厂改的咖啡馆
								3. 河岸步道
								"""),
						new ArticleDefinition("weekend-market", "周末市集", "手作、食物与旧书在同一条街",
								"features", List.of("生活"),
								"""
								# 周末市集

								市集只在周六上午出现，摊主大多是附近的居民。

								**早点去**，面包通常在十点前卖完。
								"""),
						new ArticleDefinition("policy-update", "政策速览", "本周与日常生活相关的变化",
								"headlines", List.of("时事"),
								"""
								# 政策速览

								本周的调整集中在公共空间与出行两件事上。

								| 事项 | 生效时间 |
								| --- | --- |
								| 夜间公交 | 本周五 |
								| 公园开放时间 | 下周一 |
								"""),
						new ArticleDefinition("climate-notes", "气候笔记", "换季时城市里的微小信号",
								"features", List.of("时事", "生活"),
								"""
								# 气候笔记

								梧桐叶开始变脆，傍晚的风里有一点凉意。

								这是换季的信号，也是整理衣柜的提醒。
								""")));
	}

	private static SiteDefinition travel() {
		return new SiteDefinition("demo-travel", "慢行地图", "把路线写下来，再慢慢走",
				"https://demo-travel.example.test",
				List.of(new ColumnDefinition("destinations", "目的地"),
						new ColumnDefinition("tips", "行前准备")),
				List.of("海岛", "攻略", "美食"),
				List.of(
						new ArticleDefinition("island-route", "海岛路线", "三天两夜不赶路的环岛安排",
								"destinations", List.of("海岛", "攻略"),
								"""
								# 海岛路线

								把行程压到每天两个点，剩下的时间留给海风。

								![海岛](media://%d)

								第一天住在港口附近，第二天换到岛的背面。
								"""),
						new ArticleDefinition("mountain-trail", "山间步道", "一条适合新手的半日徒步线",
								"destinations", List.of("攻略"),
								"""
								# 山间步道

								起点有补水点，终点可以坐班车回镇上。

								- 全程约六公里
								- 爬升不到三百米
								"""),
						new ArticleDefinition("packing-list", "轻装清单", "一个周末背包里真正需要的东西",
								"tips", List.of("攻略"),
								"""
								# 轻装清单

								先放证件和充电线，再放衣服。

								- 证件
								- 充电线
								- 薄外套
								- 水壶
								"""),
						new ArticleDefinition("local-food", "在地食物", "菜市场里最值得试的三样",
								"destinations", List.of("美食"),
								"""
								# 在地食物

								早市比夜市更能看出一个地方的口味。

								1. 现做的米糕
								2. 腌渍小菜
								3. 当季水果
								"""),
						new ArticleDefinition("slow-travel", "慢旅行", "少去一个景点，多坐一会儿",
								"tips", List.of("美食", "攻略"),
								"""
								# 慢旅行

								把一天拆成上午、午后和傍晚三段，每段只安排一件事。

								~~赶场~~ 不是旅行。
								""")));
	}

	record SiteDefinition(String code, String name, String tagline, String publicBaseUrl,
			List<ColumnDefinition> columns, List<String> tags, List<ArticleDefinition> articles) {
	}

	record ColumnDefinition(String code, String name) {
	}

	record ArticleDefinition(String slug, String title, String summary, String columnCode,
			List<String> tags, String bodyMarkdown) {
	}
}
