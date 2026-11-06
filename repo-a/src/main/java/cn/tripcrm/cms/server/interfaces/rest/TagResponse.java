package cn.tripcrm.cms.server.interfaces.rest;

import cn.tripcrm.cms.server.application.tag.TagSnapshot;
import cn.tripcrm.cms.server.domain.tag.Tag;

/** 单个标签的响应；引用数用于治理（合并转移、删除保护）与"引用即时可见"的可观察断言。 */
record TagResponse(Long id, String name, boolean enabled, long version, int referenceCount) {

	static TagResponse of(TagSnapshot snapshot) {
		Tag tag = snapshot.tag();
		return new TagResponse(tag.id(), tag.name(), tag.enabled(), tag.version(),
				snapshot.referenceCount());
	}
}
