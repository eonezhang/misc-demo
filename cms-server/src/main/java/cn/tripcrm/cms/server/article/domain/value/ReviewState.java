package cn.tripcrm.cms.server.article.domain.value;

/**
 * 某一份内容的审核阶段（GLOSSARY: ReviewState）：草稿、待审、被打回、已通过。
 * 待审与已通过的内容锁定不可编辑；被打回的内容编辑后回到草稿。
 */
public enum ReviewState {

	DRAFT, IN_REVIEW, REJECTED, APPROVED;

	public boolean editable() {
		return this == DRAFT || this == REJECTED;
	}

	public boolean underReview() {
		return this == IN_REVIEW;
	}
}
