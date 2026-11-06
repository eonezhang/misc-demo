package cn.tripcrm.cms.server.domain.article;

/**
 * 一次审核动作的结论：认可、打回或撤回。撤回同样落在只增不改的审核留痕里，
 * 因为它让线上内容消失，事后必须能查到是谁、为什么（spec §并发、留痕与安全）。
 */
public enum ReviewConclusion {

	APPROVE, REJECT, WITHDRAW
}
