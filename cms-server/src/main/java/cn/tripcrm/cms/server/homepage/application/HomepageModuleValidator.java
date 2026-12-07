package cn.tripcrm.cms.server.homepage.application;

import cn.tripcrm.cms.server.article.domain.repository.ArticleRepository;
import cn.tripcrm.cms.server.column.domain.Column;
import cn.tripcrm.cms.server.column.domain.ColumnRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.homepage.domain.HomepageErrorCode;
import cn.tripcrm.cms.server.homepage.domain.HomepageModule;
import cn.tripcrm.cms.server.site.domain.Site;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 把后台请求里的松散模块形状翻译成领域对象：解析栏目/文章标识、补齐类型与字段名，
 * 条数与横幅位等业务规则仍由 {@link HomepageModule} 的构造器持有，这里不重复实现。
 */
@Component
public class HomepageModuleValidator {

	private final ColumnRepository columns;
	private final ArticleRepository articles;

	public HomepageModuleValidator(ColumnRepository columns, ArticleRepository articles) {
		this.columns = columns;
		this.articles = articles;
	}

	public List<HomepageModule> validate(Site site, List<HomepageLayoutCommand.ModuleCommand> commands) {
		if (commands == null) {
			throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
					"modules", "MODULES_REQUIRED");
		}
		List<HomepageModule> modules = new ArrayList<>();
		for (int index = 0; index < commands.size(); index++) {
			HomepageLayoutCommand.ModuleCommand command = commands.get(index);
			String field = "modules[" + index + "]";
			if (command == null || command.type() == null || command.type().isBlank()) {
				throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
						field + ".type", "MODULE_TYPE_REQUIRED");
			}
			modules.add(moduleOf(site, command, field));
		}
		return List.copyOf(modules);
	}

	private HomepageModule moduleOf(Site site, HomepageLayoutCommand.ModuleCommand command, String field) {
		return switch (command.type().strip().toUpperCase(Locale.ROOT)) {
			case "LATEST" -> {
				requireSize(command.size(), field);
				Long columnId = command.columnCode() == null || command.columnCode().isBlank() ? null
						: requireColumn(site, command.columnCode(), field).id();
				yield new HomepageModule.Latest(command.size(), columnId);
			}
			case "COLUMN" -> {
				requireSize(command.size(), field);
				Column column = requireColumn(site, command.columnCode(), field);
				yield new HomepageModule.Column(column.id(), command.size(),
						Boolean.TRUE.equals(command.includeChildren()));
			}
			case "FEATURED" -> {
				List<HomepageModule.FeaturedItem> items = new ArrayList<>();
				if (command.articles() == null) {
					throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
							field + ".articles", "ARTICLES_REQUIRED");
				}
				for (int itemIndex = 0; itemIndex < command.articles().size(); itemIndex++) {
					HomepageLayoutCommand.ArticleCommand article = command.articles().get(itemIndex);
					if (article == null || article.articleId() == null) {
						throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
								field + ".articles[" + itemIndex + "].articleId", "ARTICLE_ID_REQUIRED");
					}
					// 只校验文章属于本站且未软删；上线状态由读路径决定，撤回后自动跳过。
					if (articles.findInSite(site.id(), article.articleId()).isEmpty()) {
						throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
								field + ".articles[" + itemIndex + "].articleId", "ARTICLE_NOT_FOUND");
					}
					items.add(new HomepageModule.FeaturedItem(article.articleId(),
							Boolean.TRUE.equals(article.banner())));
				}
				yield new HomepageModule.Featured(items);
			}
			default -> throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
					field + ".type", "MODULE_TYPE_NOT_SUPPORTED");
		};
	}

	private Column requireColumn(Site site, String columnCode, String field) {
		if (columnCode == null || columnCode.isBlank()) {
			throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
					field + ".columnCode", "COLUMN_REQUIRED");
		}
		return columns.findByCode(site.id(), columnCode.strip())
				.orElseThrow(() -> BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
						field + ".columnCode", "COLUMN_NOT_FOUND"));
	}

	/** 只负责"必填"；1–20 的区间由领域对象裁定，错误码统一是 SIZE_OUT_OF_RANGE。 */
	private static void requireSize(Integer size, String field) {
		if (size == null) {
			throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
					field + ".size", "SIZE_REQUIRED");
		}
	}
}
