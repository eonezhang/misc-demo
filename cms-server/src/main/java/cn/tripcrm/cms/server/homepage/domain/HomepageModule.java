package cn.tripcrm.cms.server.homepage.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 首页版式里的一个有序内容块。三种类型的参数各自封闭在对应记录里，构造即校验：
 * 条数只在 1–20 之间；指定栏目必须给出栏目；精选给出手工排序的文章列表并可标记一个横幅位。
 * 领域对象只持有 id（栏目 id / 文章 id），前台读路径再把 id 解析成可展示内容。
 */
public sealed interface HomepageModule
		permits HomepageModule.Latest, HomepageModule.Column, HomepageModule.Featured {

	int MIN_SIZE = 1;
	int MAX_SIZE = 20;

	HomepageModuleType type();

	int size();

	/** 最新发布：可选限定栏目；栏目为空表示全站最新。 */
	record Latest(int size, Long columnId) implements HomepageModule {

		public Latest {
			requireSize(size);
		}

		@Override
		public HomepageModuleType type() {
			return HomepageModuleType.LATEST;
		}
	}

	/** 指定栏目：可选是否含子栏目；栏目 id 必填。 */
	record Column(Long columnId, int size, boolean includeChildren) implements HomepageModule {

		public Column {
			Objects.requireNonNull(columnId, "columnId");
			requireSize(size);
		}

		@Override
		public HomepageModuleType type() {
			return HomepageModuleType.COLUMN;
		}
	}

	/** 精选：人工给出有序文章列表，最多一个横幅位。 */
	record Featured(List<FeaturedItem> articles) implements HomepageModule {

		public Featured {
			articles = List.copyOf(Objects.requireNonNull(articles, "articles"));
			if (articles.size() < MIN_SIZE || articles.size() > MAX_SIZE) {
				throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
						"articles", "FEATURED_SIZE_OUT_OF_RANGE");
			}
			Set<Long> ids = new LinkedHashSet<>();
			long banners = 0;
			for (FeaturedItem item : articles) {
				if (!ids.add(item.articleId())) {
					throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
							"articles", "FEATURED_ARTICLE_DUPLICATED");
				}
				if (item.banner()) {
					banners++;
				}
			}
			if (banners > 1) {
				throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
						"articles", "FEATURED_MULTIPLE_BANNERS");
			}
		}

		@Override
		public HomepageModuleType type() {
			return HomepageModuleType.FEATURED;
		}

		@Override
		public int size() {
			return articles.size();
		}
	}

	record FeaturedItem(Long articleId, boolean banner) {

		public FeaturedItem {
			Objects.requireNonNull(articleId, "articleId");
		}
	}

	private static void requireSize(int size) {
		if (size < MIN_SIZE || size > MAX_SIZE) {
			throw BusinessException.invalidField(HomepageErrorCode.INVALID_HOMEPAGE_LAYOUT,
					"size", "SIZE_OUT_OF_RANGE");
		}
	}
}
