package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.application.seed.DevDataSeeder;
import cn.tripcrm.cms.server.infrastructure.startup.DevDataSeedRunner;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 15 的 dev 演示数据：两个站点、每站两栏目五文章三标签、一个本地媒体；
 * 重复执行不产生重复行；前台能直接读到文章、导航与拼好的媒体地址。
 *
 * <p>这个测试主动调用 seeder，而不是启动 dev profile：其余测试不依赖种子数据，
 * 演示数据只在测试自己清理的范围内存在。
 */
class DevSeedTest extends HttpApiSeamTest {

	@Autowired
	private DevDataSeeder seeder;

	@Autowired
	private ApplicationContext context;

	// @AfterEach
	void removeDemoContent() {
		jdbc.update("delete from review_record where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from published_version where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from article_tag where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from article_revision where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from article where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from site_tag where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from site_config_change where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from site_config_item where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from site_column where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from media_asset where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from site_membership where site_id in"
				+ " (select id from site where site_code like 'demo-%')");
		jdbc.update("delete from site where site_code like 'demo-%'");
		jdbc.update("delete from staff_account where username in ('demo-editor', 'demo-auditor')");
	}

	@Test
	void seedingIsIdempotentAndProducesClickableContent() throws Exception {
		assertThat(context.getBeansOfType(DevDataSeedRunner.class))
				.as("非 dev profile 不注册种子 runner").isEmpty();

		DevDataSeeder.SeedReport first = seeder.seed();
		assertThat(first.seeded()).isTrue();
		assertThat(first).isEqualTo(new DevDataSeeder.SeedReport(true, 2, 4, 10, 6));

		DevDataSeeder.SeedReport second = seeder.seed();
		assertThat(second.seeded()).as("重复启动不重复灌入").isFalse();
		assertThat(jdbc.queryForObject("select count(*) from site where site_code like 'demo-%'",
				Integer.class)).isEqualTo(2);
		assertThat(count("site_column")).isEqualTo(4);
		assertThat(count("article")).isEqualTo(10);
		assertThat(count("site_tag")).isEqualTo(6);
		assertThat(count("published_version")).isEqualTo(10);
		assertThat(count("media_asset")).isEqualTo(2);
		String relativeAddress = jdbc.queryForObject("select relative_address from media_asset"
				+ " where site_id = (select id from site where site_code = 'demo-news')", String.class);
		assertThat(MEDIA_STORAGE_ROOT.resolve(relativeAddress))
				.as("演示媒体指向本地存储目录").exists();

		Map<String, Object> page = jsonOf(get("/api/public/sites/demo-news/articles?size=50"));
		assertThat(page).containsEntry("total", 5);
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> items = (List<Map<String, Object>>) page.get("items");
		assertThat(items).hasSize(5);
		assertThat(items).allSatisfy(item -> assertThat((String) item.get("coverMediaUrl"))
				.startsWith("https://localhost:8081/uploads/"));

		assertThat(jsonArrayOf(get("/api/public/sites/demo-news/navigation"))).hasSize(2);

		Map<String, Object> detail = jsonOf(get("/api/public/sites/demo-news/articles/morning-brief"));
		assertThat((String) detail.get("bodyHtml"))
				.contains("https://localhost:8081/uploads/")
				.doesNotContain("media://");
	}

	private int count(String table) {
		return jdbc.queryForObject("select count(*) from " + table
				+ " where site_id in (select id from site where site_code like 'demo-%')", Integer.class);
	}
}
