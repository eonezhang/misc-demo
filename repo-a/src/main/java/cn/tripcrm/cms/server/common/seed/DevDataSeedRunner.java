package cn.tripcrm.cms.server.common.seed;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 只在 {@code dev} profile 下灌入演示数据（工单 15）。生产不激活这个 profile，
 * 因此演示站点、演示账号与本地媒体文件都不会出现在生产库里。
 *
 * <p>排在超管出生之后（{@link Ordered} 10 对 0），演示站点才能把演示编辑与审核人放进成员关系。
 */
@Component
@Profile("dev")
@Order(10)
@DependsOnDatabaseInitialization
public class DevDataSeedRunner implements ApplicationRunner {

	private final DevDataSeeder seeder;
	private final DevShowcaseDataSeeder showcaseSeeder;

	public DevDataSeedRunner(DevDataSeeder seeder, DevShowcaseDataSeeder showcaseSeeder) {
		this.seeder = seeder;
		this.showcaseSeeder = showcaseSeeder;
	}

	@Override
	public void run(ApplicationArguments args) {
		seeder.seed();
		showcaseSeeder.seed();
	}
}
