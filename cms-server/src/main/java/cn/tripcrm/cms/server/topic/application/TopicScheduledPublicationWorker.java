package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.site.domain.SiteRepository;
import cn.tripcrm.cms.server.topic.domain.LoadedTopic;
import cn.tripcrm.cms.server.topic.domain.PublishedTopicVersion;
import cn.tripcrm.cms.server.topic.domain.TopicMediaReferences;
import cn.tripcrm.cms.server.topic.domain.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** 一条预约的独立事务；批量轮询只负责认领，不能把所有专题绑在同一事务。 */
@Service
public class TopicScheduledPublicationWorker {
	private final TopicRepository repository;
	private final TopicMediaReferences mediaReferences;
	private final TopicContentPreparer contentPreparer;
	private final SiteRepository sites;
	private final TopicPublicCache publicCache;

	public TopicScheduledPublicationWorker(TopicRepository repository, TopicMediaReferences mediaReferences,
			TopicContentPreparer contentPreparer, SiteRepository sites, TopicPublicCache publicCache) {
		this.repository = repository;
		this.mediaReferences = mediaReferences;
		this.contentPreparer = contentPreparer;
		this.sites = sites;
		this.publicCache = publicCache;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public boolean publishDue(Long topicId, Long siteId, Instant now) {
		return repository.findScheduledForUpdate(siteId, topicId, now).map(loaded -> {
			boolean enabled = sites.findAllByIds(List.of(siteId)).stream().findFirst()
					.map(site -> site.enabled()).orElse(false);
			if (!enabled) {
				LoadedTopic.TransitionOutcome voided = loaded.voidDueSchedule(now,
						"The site was disabled before the scheduled publication time.");
				repository.save(voided.updated().topic(), voided.updated().revision(), loaded.topic().version(), false);
				repository.append(voided.record());
				return false;
			}
			LoadedTopic.ReviewOutcome result = loaded.publishDue(now);
			repository.save(result.updated().topic(), result.updated().revision(), loaded.topic().version(), false);
			PublishedTopicVersion published = repository.publish(result.published());
			mediaReferences.replace(published.siteId(), "PUBLISHED_VERSION", published.id(),
					contentPreparer.mediaIds(published.content()));
			repository.append(result.record());
			publicCache.invalidate(siteId, result.updated().topic().slug());
			return true;
		}).orElse(false);
	}
}
