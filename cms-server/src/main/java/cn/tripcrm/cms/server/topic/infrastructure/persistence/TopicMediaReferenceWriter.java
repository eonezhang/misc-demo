package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import cn.tripcrm.cms.server.topic.domain.TopicMediaReferences;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class TopicMediaReferenceWriter implements TopicMediaReferences {
	private final JdbcTemplate jdbc;
	public TopicMediaReferenceWriter(JdbcTemplate jdbc) { this.jdbc=jdbc; }
	@Override public void replace(Long siteId,String type,Long id,List<Long> mediaIds) {
		List<Long> existing=new ArrayList<>();
		for(Long mediaId:mediaIds.stream().sorted().distinct().toList()) {
			List<Long> locked=jdbc.queryForList("select id from media_asset where id=? and site_id=? and deleted_at is null for update",Long.class,mediaId,siteId);
			if(!locked.isEmpty()) existing.add(mediaId);
		}
		jdbc.update("delete from topic_media_reference where owner_type=? and owner_id=?",type,id);
		for(Long mediaId:existing) jdbc.update("insert into topic_media_reference(site_id,owner_type,owner_id,media_id) values (?,?,?,?)",siteId,type,id,mediaId);
	}
}
