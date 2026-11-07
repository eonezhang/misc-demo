package cn.tripcrm.cms.server.application.homepage;

import java.util.List;

/**
 * 后台整版更新首页版式的请求：expectedVersion 守乐观锁，modules 的顺序就是渲染顺序。
 * 模块类型与参数在这里是松散形状，由应用层翻译成领域对象时逐项校验。
 */
public record HomepageLayoutCommand(Long expectedVersion, List<ModuleCommand> modules) {

	public record ModuleCommand(String type, Integer size, String columnCode, Boolean includeChildren,
			List<ArticleCommand> articles) {
	}

	public record ArticleCommand(Long articleId, Boolean banner) {
	}
}
