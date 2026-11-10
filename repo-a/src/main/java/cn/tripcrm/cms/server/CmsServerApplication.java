package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.article.infrastructure.startup.RerenderAllRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class CmsServerApplication {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(CmsServerApplication.class, args);
		if (RerenderAllRunner.requested(args)) {
			// 运维任务：runner 已完成重写，关闭上下文并以 0 退出；失败会以异常结束启动并留下非 0 退出码。
			System.exit(SpringApplication.exit(context));
		}
	}

}
