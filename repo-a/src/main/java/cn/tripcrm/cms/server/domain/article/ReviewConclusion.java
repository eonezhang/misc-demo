package cn.tripcrm.cms.server.domain.article;

/** 一次审核动作的结论：认可或打回。审核留痕只记结论，不提供修改或删除。 */
public enum ReviewConclusion {

	APPROVE, REJECT
}
