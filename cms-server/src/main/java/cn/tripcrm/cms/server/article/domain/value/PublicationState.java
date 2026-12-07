package cn.tripcrm.cms.server.article.domain.value;

/**
 * 一篇文章的线上事实（GLOSSARY: PublicationState）：未上线、已上线、已撤回。
 * 它不因编辑动作而改变——编辑改变的是 Revision 的 ReviewState。
 */
public enum PublicationState {

	NOT_PUBLISHED, PUBLISHED, WITHDRAWN
}
