package cn.tripcrm.cms.server.topic.domain;

public enum TopicReviewState {
	DRAFT, IN_REVIEW, APPROVED, REJECTED;
	public boolean editable() { return this == DRAFT || this == REJECTED; }
}
