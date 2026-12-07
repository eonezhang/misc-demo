package cn.tripcrm.cms.server.topic.domain;

import java.util.List;
public interface TopicMediaReferences {
	void replace(Long siteId,String ownerType,Long ownerId,List<Long> mediaIds);
}
