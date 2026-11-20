package cn.tripcrm.cms.server.staff.infrastructure.startup;

import cn.tripcrm.cms.server.staff.application.SuperAdminBootstrap;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 启动即出生：Flyway 建好表之后才运行，因此本步骤不需要任何"表是否存在"的判断。
 */
@Component
@Order(0)
@DependsOnDatabaseInitialization
public class SuperAdminBootstrapRunner implements ApplicationRunner {

	private final SuperAdminBootstrap bootstrap;

	public SuperAdminBootstrapRunner(SuperAdminBootstrap bootstrap) {
		this.bootstrap = bootstrap;
	}

	@Override
	public void run(ApplicationArguments args) {
		bootstrap.provision();
	}
}
