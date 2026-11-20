package cn.tripcrm.cms.server.homepage.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 首页模块扇出用的虚拟线程执行器。Java 25 的 StructuredTaskScope 仍是预览特性，
 * 构建未开启 --enable-preview；这里用"每个任务一个虚拟线程 + invokeAll 的截止时间与取消"
 * 得到同样的边界：并发数由模块数决定、超时即取消未完成任务、单个模块失败只影响自己。
 */
@Configuration(proxyBeanMethods = false)
public class HomepageAggregationConfig {

	@Bean(destroyMethod = "close")
	ExecutorService homepageAggregationExecutor() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}
}
