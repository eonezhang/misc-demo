package cn.tripcrm.cms.server.domain.homepage;

/** 首页模块只有三种（spec §信息架构与首页版式）；请求其他类型在组装领域对象时被拒。 */
public enum HomepageModuleType {
	LATEST,
	COLUMN,
	FEATURED
}
