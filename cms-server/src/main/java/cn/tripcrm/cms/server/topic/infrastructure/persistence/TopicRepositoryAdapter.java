package cn.tripcrm.cms.server.topic.infrastructure.persistence;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.topic.domain.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class TopicRepositoryAdapter implements TopicRepository {
	private final TopicJpaRepository topics;
	private final TopicRevisionJpaRepository revisions;
	private final PublishedTopicVersionJpaRepository published;
	private final TopicReviewRecordJpaRepository records;
	private final TopicPersistenceMapper mapper;
	private final TopicContentCodec codec;
	private final JdbcTemplate jdbc;
	public TopicRepositoryAdapter(TopicJpaRepository topics, TopicRevisionJpaRepository revisions,
		PublishedTopicVersionJpaRepository published, TopicReviewRecordJpaRepository records, TopicPersistenceMapper mapper, TopicContentCodec codec, JdbcTemplate jdbc) {
		this.topics=topics; this.revisions=revisions; this.published=published; this.records=records; this.mapper=mapper; this.codec=codec; this.jdbc=jdbc;
	}
	@Override public Optional<LoadedTopic> findInSite(Long siteId, Long id) {
		return topics.findBySiteIdAndIdAndDeletedAtIsNull(siteId,id).flatMap(t->revisions.findBySiteIdAndTopicIdAndActiveTrue(siteId,id)
			.or(()->revisions.findFirstBySiteIdAndTopicIdOrderByIdDesc(siteId,id)).map(r->new LoadedTopic(mapper.topic(t),mapper.revision(r))));
	}
	@Override public LoadedTopic insert(Topic topic,TopicRevision revision) {
		try { TopicEntity saved=topics.saveAndFlush(mapper.entity(topic)); TopicRevisionEntity savedRevision=revisions.saveAndFlush(mapper.entity(revision,saved.getId()));
			return new LoadedTopic(mapper.topic(saved),mapper.revision(savedRevision));
		} catch(DataIntegrityViolationException violation) { throw translate(violation,topic.slug()); }
	}
	@Override public LoadedTopic save(Topic topic,TopicRevision revision,long expected,boolean newRevision) {
		try {
			if(topics.update(topic.siteId(),topic.id(),topic.slug(),topic.publicationState().name(),topic.publishedAt(),topic.version(),topic.updatedBy(),topic.updatedAt(),expected)==0) throw conflict(topic.id());
			TopicRevisionEntity saved;
			if(newRevision) { revisions.deactivate(topic.siteId(),topic.id()); saved=revisions.saveAndFlush(mapper.entity(revision,topic.id())); }
			else { saved=mapper.entity(revision,topic.id()); saved=revisions.saveAndFlush(saved); }
			return new LoadedTopic(topic,mapper.revision(saved));
		} catch(DataIntegrityViolationException violation) { throw translate(violation,topic.slug()); }
	}
	@Override public void softDelete(Topic topic,long expected) {
		if(topics.delete(topic.siteId(),topic.id(),topic.version(),topic.updatedBy(),topic.updatedAt(),expected)==0) throw conflict(topic.id());
	}
	@Override public PublishedTopicVersion publish(PublishedTopicVersion value) {
		published.supersede(value.siteId(),value.topicId(),value.publishedAt());
		published.pruneHistoryMediaReferences(value.topicId());
		published.pruneHistory(value.topicId());
		return mapper.published(published.saveAndFlush(mapper.entity(value)));
	}
	@Override public Optional<PublishedTopicVersion> findCurrent(Long siteId,Long id) { return published.findBySiteIdAndTopicIdAndSupersededAtIsNull(siteId,id).map(mapper::published); }
	@Override public Optional<PublishedTopicVersion> findPublic(Long siteId,String slug) { return published.findPublic(siteId,slug).map(mapper::published); }
	@Override public PublicTopicPage listPublic(Long siteId, int page, int size) {
		List<PublishedTopicVersion> rows = jdbc.query("""
				select p.* from topic t
				join published_topic_version p on p.topic_id=t.id and p.superseded_at is null
				where t.site_id=? and t.publication_state='PUBLISHED' and t.deleted_at is null
				order by p.published_at desc,t.id desc limit ? offset ?
				""", (result, row) -> new PublishedTopicVersion(result.getLong("id"),
				result.getLong("site_id"), result.getLong("topic_id"), result.getLong("revision_id"),
				readContent(result.getString("content_json")), result.getTimestamp("published_at").toInstant()),
				siteId, size, (long) page * size);
		Long total = jdbc.queryForObject("select count(*) from topic t where t.site_id=?"
				+ " and t.publication_state='PUBLISHED' and t.deleted_at is null"
				+ " and exists (select 1 from published_topic_version p where p.topic_id=t.id and p.superseded_at is null)", Long.class, siteId);
		return new PublicTopicPage(rows, total == null ? 0 : total);
	}
	private TopicContent readContent(String content) {
		try { return codec.read(content); }
		catch (RuntimeException failure) { throw new IllegalStateException("Cannot read published topic content", failure); }
	}
	@Override public TopicReviewRecord append(TopicReviewRecord value) { return mapper.record(records.saveAndFlush(mapper.entity(value))); }
	@Override public List<TopicReviewRecord> records(Long siteId,Long id) { return records.findBySiteIdAndTopicIdOrderByCreatedAtAsc(siteId,id).stream().map(mapper::record).toList(); }
	@Override public TopicPage list(Long siteId,String query,TopicPublicationState state,TopicReviewState review,int page,int size) {
		StringBuilder where=new StringBuilder("t.site_id=? and t.deleted_at is null"); java.util.List<Object> args=new java.util.ArrayList<>(); args.add(siteId);
		if(query!=null&&!query.isBlank()) { where.append(" and (r.content_json->>'title' ilike ? or t.slug ilike ?)"); String pattern="%"+query.strip()+"%"; args.add(pattern); args.add(pattern); }
		if(state!=null) { where.append(" and t.publication_state=?"); args.add(state.name()); }
		if(review!=null) { where.append(" and r.review_state=?"); args.add(review.name()); }
		String from=" from topic t join topic_revision r on r.topic_id=t.id and r.id=(select max(id) from topic_revision where topic_id=t.id) where "+where;
		long total=jdbc.queryForObject("select count(*)"+from,Long.class,args.toArray());
		List<Object> paged=new java.util.ArrayList<>(args); paged.add(size); paged.add((long)page*size);
		List<Long> ids=jdbc.queryForList("select t.id"+from+" order by t.updated_at desc,t.id desc limit ? offset ?",Long.class,paged.toArray());
		return new TopicPage(ids.stream().map(id->findInSite(siteId,id).orElseThrow()).toList(),total);
	}
	@Override public TopicPage reviewQueue(Long siteId,int page,int size) {
		List<Long> ids=jdbc.queryForList("select r.topic_id from topic_revision r join topic t on t.id=r.topic_id and t.deleted_at is null where r.site_id=? and r.review_state='IN_REVIEW' and r.active=true order by r.submitted_at desc limit ? offset ?",Long.class,siteId,size,(long)page*size);
		long total=jdbc.queryForObject("select count(*) from topic_revision r join topic t on t.id=r.topic_id and t.deleted_at is null where r.site_id=? and r.review_state='IN_REVIEW' and r.active=true",Long.class,siteId);
		return new TopicPage(ids.stream().map(id->findInSite(siteId,id).orElseThrow()).toList(),total);
	}
	@Override public List<DueTopic> findDueIds(Instant now,int limit) {
		return revisions.findDue(now,limit).stream().map(revisions::findById).flatMap(Optional::stream)
				.map(revision->new DueTopic(revision.getTopicId(),revision.getSiteId())).toList();
	}
	@Override public Optional<LoadedTopic> findScheduledForUpdate(Long siteId,Long topicId,Instant now) {
		return revisions.findScheduledForUpdate(siteId,topicId,now).stream().findFirst()
				.flatMap(revisions::findById).map(mapper::revision).flatMap(revision->findInSite(siteId,topicId));
	}
	private BusinessException conflict(Long id) { return new BusinessException(TopicErrorCode.TOPIC_VERSION_CONFLICT,id,0L,null); }
	private static RuntimeException translate(DataIntegrityViolationException violation,String slug) {
		Throwable cause=violation; while(cause!=null) { if(cause.getMessage()!=null&&cause.getMessage().contains("uq_topic_slug_active")) return new BusinessException(TopicErrorCode.TOPIC_SLUG_CONFLICT,slug); cause=cause.getCause(); }
		return violation;
	}
}
