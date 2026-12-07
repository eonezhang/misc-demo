package cn.tripcrm.cms.server.article.infrastructure.startup;

import cn.tripcrm.cms.server.article.application.write.ArticleBodyRerender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * {@code --rerender-all} 启动参数触发的全库重渲染（ADR-0003）。
 *
 * <p>这是刻意的"启动参数而非 HTTP 接口"：全库重写是不可低估的写操作，不能因为一次误调用
 * 就在运行中的服务上发生。应用启动完成后立刻执行；{@code CmsServerApplication#main}
 * 检测到同一参数时会在本 runner 结束后关闭上下文并以 0 退出。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@DependsOnDatabaseInitialization
public class RerenderAllRunner implements ApplicationRunner {

	/** 与 ADR-0003 的写法一致；不带值即可，如 {@code java -jar app.jar --rerender-all}。 */
	public static final String OPTION = "rerender-all";

	private static final Logger log = LoggerFactory.getLogger(RerenderAllRunner.class);

	private final ArticleBodyRerender rerender;

	public RerenderAllRunner(ArticleBodyRerender rerender) {
		this.rerender = rerender;
	}

	public static boolean requested(ApplicationArguments args) {
		return requested(args.getSourceArgs());
	}

	/** 只有存在该参数且没有被显式写成 false 时才触发；{@code --rerender-all=false} 不算触发。 */
	public static boolean requested(String[] args) {
		String prefix = "--" + OPTION + "=";
		return Arrays.stream(args).anyMatch(argument -> argument.equals("--" + OPTION)
				|| (argument.startsWith(prefix)
						&& !"false".equalsIgnoreCase(argument.substring(prefix.length()))));
	}

	@Override
	public void run(ApplicationArguments args) {
		if (!requested(args)) {
			return;
		}
		ArticleBodyRerender.RerenderReport report = rerender.rerenderAll();
		log.info("Rerendered all article bodies: revisions {}/{} updated, published versions {}/{} updated",
				report.revisionsUpdated(), report.revisionsScanned(),
				report.publishedVersionsUpdated(), report.publishedVersionsScanned());
	}
}
