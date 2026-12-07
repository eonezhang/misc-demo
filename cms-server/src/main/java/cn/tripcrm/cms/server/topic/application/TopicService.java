package cn.tripcrm.cms.server.topic.application;

import cn.tripcrm.cms.server.article.domain.query.PublishedArticleFilter;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleList;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleSort;
import cn.tripcrm.cms.server.article.domain.repository.PublishedArticleRepository;
import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.error.CommonErrorCode;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.application.StaffUsernameResolver;
import cn.tripcrm.cms.server.topic.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class TopicService {
	private final SiteContextAuthorizer authorizer;
	private final TopicRepository repository;
	private final TopicContentPreparer preparer;
	private final TopicPublishValidator validator;
	private final TopicMediaReferences mediaReferences;
	private final Clock clock;
	private final TopicPublicCache publicCache;
	private final PublishedArticleRepository publishedArticles;
	private final StaffUsernameResolver usernames;
	public TopicService(SiteContextAuthorizer authorizer,TopicRepository repository,TopicContentPreparer preparer,TopicPublishValidator validator,TopicMediaReferences mediaReferences,Clock clock,TopicPublicCache publicCache,PublishedArticleRepository publishedArticles,StaffUsernameResolver usernames) {
		this.authorizer=authorizer;this.repository=repository;this.preparer=preparer;this.validator=validator;this.mediaReferences=mediaReferences;this.clock=clock;this.publicCache=publicCache;this.publishedArticles=publishedArticles;this.usernames=usernames;
	}
	@Transactional public TopicSnapshot create(String siteCode,long actorId,TopicCommand command) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_CREATE);
		TopicContent content=preparer.prepare(site,command);
		LoadedTopic created=LoadedTopic.create(site.id(),content.withSlug(Topic.validateSlug(command.slug())),actorId,Instant.now(clock));
		LoadedTopic stored=repository.insert(created.topic(),created.revision());
		mediaReferences.replace(site.id(),"REVISION",stored.revision().id(),preparer.mediaIds(content));
		publicCache.invalidate(site.id(),stored.topic().slug());
		return snapshot(site,stored);
	}
	@Transactional(readOnly=true) public TopicSnapshot get(String siteCode,long actorId,long id) {
		Site site=authorizer.requireMember(siteCode,actorId); LoadedTopic loaded=require(site,id);
		if(!loaded.ownedBy(actorId)&&!authorizer.hasPermission(site,actorId,Permission.TOPIC_READ_ANY)) throw new BusinessException(CommonErrorCode.FORBIDDEN);
		return snapshot(site,loaded);
	}
	@Transactional(readOnly=true) public TopicRepository.TopicPage list(String siteCode,long actorId,String query,TopicPublicationState state,TopicReviewState review,int page,int size) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_READ_ANY); return repository.list(site.id(),query,state,review,page,size);
	}
	@Transactional(readOnly=true) public PublishedArticleList articleCandidates(String siteCode,long actorId,String query,int page,int size) {
		Site site=authorizer.requireMember(siteCode,actorId);
		if(!authorizer.hasPermission(site,actorId,Permission.TOPIC_CREATE)&&!authorizer.hasPermission(site,actorId,Permission.TOPIC_UPDATE)) throw new BusinessException(CommonErrorCode.FORBIDDEN);
		String title=query==null||query.isBlank()?null:query.strip();
		return publishedArticles.findPublished(site.id(),new PublishedArticleFilter(List.of(),null,title,PublishedArticleSort.PUBLISHED_AT_DESC,(long)page*size,size));
	}
	@Transactional public TopicSnapshot update(String siteCode,long actorId,long id,TopicCommand command) {
		long expected=requireVersion(command.expectedVersion()); Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_UPDATE); LoadedTopic loaded=requireOwned(site,id,actorId);
		TopicContent content=preparer.prepare(site,command); LoadedTopic.EditOutcome edit=loaded.edit(command.slug(),content,expected,actorId,Instant.now(clock));
		LoadedTopic saved=repository.save(edit.updated().topic(),edit.updated().revision(),expected,edit.newRevision());
		mediaReferences.replace(site.id(),"REVISION",saved.revision().id(),preparer.mediaIds(saved.revision().content()));
		if(loaded.topic().slug()==null) publicCache.invalidate(site.id(),saved.topic().slug());
		return snapshot(site,saved);
	}
	@Transactional public TopicSnapshot duplicate(String siteCode,long actorId,long id) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_CREATE); LoadedTopic source=require(site,id); TopicContent original=source.revision().content();
		TopicCommand command=new TopicCommand(null,original.title()+"（副本）",null,original.summary(),original.coverMediaId(),original.presentation(),original.sections(),original.seo());
		return create(siteCode,actorId,command);
	}
	@Transactional public void delete(String siteCode,long actorId,long id,long expected) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_DELETE); LoadedTopic loaded=require(site,id); repository.softDelete(loaded.softDelete(actorId,Instant.now(clock)),expected);
		publicCache.invalidate(site.id(),loaded.topic().slug());
	}
	@Transactional public TopicSnapshot submit(String siteCode,long actorId,long id,long expected,String note) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_SUBMIT); LoadedTopic loaded=requireOwned(site,id,actorId); validator.validate(site,loaded.revision().content()); preparer.validateReferences(site,loaded.revision().content());
		LoadedTopic submitted=loaded.submit(note,expected,actorId,Instant.now(clock));
		LoadedTopic saved=repository.save(submitted.topic(),submitted.revision(),expected,false);
		return snapshot(site,saved);
	}
	@Transactional public TopicSnapshot withdrawSubmission(String siteCode,long actorId,long id,long expected) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_WITHDRAW_SUBMISSION); LoadedTopic loaded=requireOwned(site,id,actorId); LoadedTopic changed=loaded.withdrawSubmission(expected,actorId,Instant.now(clock));
		return snapshot(site,repository.save(changed.topic(),changed.revision(),expected,false));
	}
	@Transactional public TopicSnapshot review(String siteCode,long actorId,long id,long expected,boolean approve,String reason,Instant publishAt) {
		Site site=authorizer.requirePermission(siteCode,actorId,approve?Permission.TOPIC_APPROVE:Permission.TOPIC_REJECT); LoadedTopic loaded=require(site,id);
		LoadedTopic.ReviewOutcome outcome=loaded.review(approve,reason,publishAt,expected,actorId,Instant.now(clock)); LoadedTopic saved=repository.save(outcome.updated().topic(),outcome.updated().revision(),expected,false);
		if(outcome.published()!=null) { PublishedTopicVersion frozen=repository.publish(outcome.published()); mediaReferences.replace(site.id(),"PUBLISHED_VERSION",frozen.id(),preparer.mediaIds(frozen.content())); }
		if(outcome.published()!=null) publicCache.invalidate(site.id(),saved.topic().slug());
		repository.append(outcome.record()); return snapshot(site,saved);
	}
	@Transactional public TopicSnapshot withdraw(String siteCode,long actorId,long id,long expected,String reason) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_WITHDRAW); LoadedTopic.TransitionOutcome changed=require(site,id).withdraw(reason,expected,actorId,Instant.now(clock));
		LoadedTopic saved=repository.save(changed.updated().topic(),changed.updated().revision(),expected,false); repository.append(changed.record());
		publicCache.invalidate(site.id(),saved.topic().slug()); return snapshot(site,saved);
	}
	@Transactional public TopicSnapshot cancelSchedule(String siteCode,long actorId,long id,long expected) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_CANCEL_SCHEDULED_PUBLICATION); LoadedTopic.TransitionOutcome changed=require(site,id).cancelSchedule(expected,actorId,Instant.now(clock));
		LoadedTopic saved=repository.save(changed.updated().topic(),changed.updated().revision(),expected,false); repository.append(changed.record()); return snapshot(site,saved);
	}
	@Transactional(readOnly=true) public TopicRepository.TopicPage reviewQueue(String siteCode,long actorId,int page,int size) {
		Site site=authorizer.requireMember(siteCode,actorId); if(!authorizer.hasPermission(site,actorId,Permission.TOPIC_APPROVE)&&!authorizer.hasPermission(site,actorId,Permission.TOPIC_REJECT)) throw new BusinessException(CommonErrorCode.FORBIDDEN);
		return repository.reviewQueue(site.id(),page,size);
	}
	@Transactional(readOnly=true) public List<TopicReviewRecord> records(String siteCode,long actorId,long id) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_READ_HISTORY); require(site,id); return repository.records(site.id(),id);
	}
	@Transactional(readOnly=true) public TopicPreview contentForPreview(String siteCode,long actorId,long id) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_READ_ANY);
		LoadedTopic loaded=require(site,id);
		return new TopicPreview(site,id,loaded.topic().slug(),loaded.revision().content());
	}
	@Transactional public TopicPreview preview(String siteCode,long actorId,long id,TopicCommand command) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_UPDATE);
		LoadedTopic loaded=requireOwned(site,id,actorId);
		String slug=command.slug()==null?loaded.topic().slug():command.slug();
		return new TopicPreview(site,id,slug,preparer.prepare(site,command).withSlug(slug));
	}
	@Transactional(readOnly=true) public TopicDiff diff(String siteCode,long actorId,long id) {
		Site site=authorizer.requirePermission(siteCode,actorId,Permission.TOPIC_READ_ANY); LoadedTopic loaded=require(site,id);
		return TopicDiff.between(repository.findCurrent(site.id(),id).map(PublishedTopicVersion::content).orElse(null),loaded.revision().content());
	}
	private TopicSnapshot snapshot(Site site,LoadedTopic loaded) { return TopicSnapshot.of(loaded,usernames.resolve(loaded.topic().authorId()),repository.findCurrent(site.id(),loaded.topic().id()).map(PublishedTopicVersion::content).orElse(null),preparer.warnings(site,loaded.revision().content())); }
	private LoadedTopic require(Site site,long id) { return repository.findInSite(site.id(),id).orElseThrow(()->new BusinessException(TopicErrorCode.TOPIC_NOT_FOUND)); }
	private LoadedTopic requireOwned(Site site,long id,long actorId) { LoadedTopic loaded=require(site,id); if(!loaded.ownedBy(actorId)) throw new BusinessException(CommonErrorCode.FORBIDDEN); return loaded; }
	private static long requireVersion(Long expected) { if(expected==null) throw new IllegalArgumentException("expectedVersion is required"); return expected; }
}
