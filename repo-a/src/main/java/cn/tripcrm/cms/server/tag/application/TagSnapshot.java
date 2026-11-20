package cn.tripcrm.cms.server.tag.application;

import cn.tripcrm.cms.server.tag.domain.Tag;

/** 单个标签的读模型：领域对象加上它当前的引用数（引用数不属于标签自身的版本化状态）。 */
public record TagSnapshot(Tag tag, int referenceCount) {
}
