package cn.tripcrm.cms.server.article.domain.value;

/**
 * 一次审核动作的结论：认可、打回、撤回、预约到点上线或预约作废。它们都落在只增不改的
 * 审核留痕里：撤回让线上内容消失，预约到点上线记录了真正的发布时刻，预约作废解释了预约为何没有生效
 * （spec §并发、留痕与安全）。
 */
public enum ReviewConclusion {

	APPROVE, REJECT, WITHDRAW, PUBLISH, SCHEDULE_VOIDED
}
