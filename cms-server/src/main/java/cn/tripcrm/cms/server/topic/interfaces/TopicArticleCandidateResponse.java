package cn.tripcrm.cms.server.topic.interfaces;

/** 专题搭建器选择文章所需的最小内部身份，不暴露文章草稿或审核信息。 */
public record TopicArticleCandidateResponse(long id, String title) {
}
