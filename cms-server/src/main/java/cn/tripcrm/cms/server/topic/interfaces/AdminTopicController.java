package cn.tripcrm.cms.server.topic.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.article.domain.query.PublishedArticleList;
import cn.tripcrm.cms.server.topic.application.TopicService;
import cn.tripcrm.cms.server.topic.domain.TopicPublicationState;
import cn.tripcrm.cms.server.topic.domain.TopicRepository;
import cn.tripcrm.cms.server.topic.domain.TopicDiff;
import cn.tripcrm.cms.server.topic.domain.TopicReviewState;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@InvalidRequestCode("TOPIC_INVALID_DOCUMENT")
public class AdminTopicController {
	private final TopicService topics;
	private final CurrentStaffAccount account;
	private final TopicWebMapper mapper;
	public AdminTopicController(TopicService topics,CurrentStaffAccount account,TopicWebMapper mapper) { this.topics=topics;this.account=account;this.mapper=mapper; }
	@PostMapping("/api/admin/sites/{siteCode}/topics")
	public ResponseEntity<TopicResponse> create(@PathVariable String siteCode,@Valid @RequestBody TopicRequests.Save request,Authentication auth) {
		TopicResponse result=mapper.response(topics.create(siteCode,actor(auth),mapper.command(request)));
		return ResponseEntity.created(URI.create("/api/admin/sites/"+siteCode+"/topics/"+result.id())).body(result);
	}
	@GetMapping("/api/admin/sites/{siteCode}/topics/{id}")
	public TopicResponse get(@PathVariable String siteCode,@PathVariable long id,Authentication auth) { return mapper.response(topics.get(siteCode,actor(auth),id)); }
	@GetMapping("/api/admin/sites/{siteCode}/topics")
	public PageResponse<TopicResponse> list(@PathVariable String siteCode,@RequestParam(required=false) String query,@RequestParam(required=false) TopicPublicationState publicationState,
		@RequestParam(required=false) TopicReviewState reviewState,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="20") @Min(1) @Max(100) int size,Authentication auth) {
		TopicRepository.TopicPage result=topics.list(siteCode,actor(auth),query,publicationState,reviewState,page,size);
		return PageResponse.of(result.items().stream().map(item->mapper.response(topics.get(siteCode,actor(auth),item.topic().id()))).toList(),result.total(),page,size);
	}
	@GetMapping("/api/admin/sites/{siteCode}/topics/article-candidates")
	public PageResponse<TopicArticleCandidateResponse> articleCandidates(@PathVariable String siteCode,@RequestParam(required=false) String q,
		@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="20") @Min(1) @Max(50) int size,Authentication auth) {
		PublishedArticleList result=topics.articleCandidates(siteCode,actor(auth),q,page,size);
		return PageResponse.of(result.items().stream().map(item->new TopicArticleCandidateResponse(item.articleId(),item.title())).toList(),result.total(),page,size);
	}
	@PutMapping("/api/admin/sites/{siteCode}/topics/{id}")
	public TopicResponse update(@PathVariable String siteCode,@PathVariable long id,@Valid @RequestBody TopicRequests.Save request,Authentication auth) { return mapper.response(topics.update(siteCode,actor(auth),id,mapper.command(request))); }
	@PostMapping("/api/admin/sites/{siteCode}/topics/{id}/duplicate")
	public TopicResponse duplicate(@PathVariable String siteCode,@PathVariable long id,Authentication auth) { return mapper.response(topics.duplicate(siteCode,actor(auth),id)); }
	@DeleteMapping("/api/admin/sites/{siteCode}/topics/{id}")
	public ResponseEntity<Void> delete(@PathVariable String siteCode,@PathVariable long id,@RequestParam long expectedVersion,Authentication auth) { topics.delete(siteCode,actor(auth),id,expectedVersion); return ResponseEntity.noContent().build(); }
	@PostMapping("/api/admin/sites/{siteCode}/topics/{id}/submission")
	public TopicResponse submit(@PathVariable String siteCode,@PathVariable long id,@Valid @RequestBody TopicRequests.Submit request,Authentication auth) { return mapper.response(topics.submit(siteCode,actor(auth),id,request.expectedVersion(),request.note())); }
	@DeleteMapping("/api/admin/sites/{siteCode}/topics/{id}/submission")
	public TopicResponse withdrawSubmission(@PathVariable String siteCode,@PathVariable long id,@RequestParam long expectedVersion,Authentication auth) { return mapper.response(topics.withdrawSubmission(siteCode,actor(auth),id,expectedVersion)); }
	@PostMapping("/api/admin/sites/{siteCode}/topics/{id}/review")
	public TopicResponse review(@PathVariable String siteCode,@PathVariable long id,@Valid @RequestBody TopicRequests.Review request,Authentication auth) { return mapper.response(topics.review(siteCode,actor(auth),id,request.expectedVersion(),"APPROVE".equals(request.decision()),request.reason(),request.publishAt())); }
	@PostMapping("/api/admin/sites/{siteCode}/topics/{id}/withdrawal")
	public TopicResponse withdraw(@PathVariable String siteCode,@PathVariable long id,@Valid @RequestBody TopicRequests.Withdraw request,Authentication auth) { return mapper.response(topics.withdraw(siteCode,actor(auth),id,request.expectedVersion(),request.reason())); }
	@DeleteMapping("/api/admin/sites/{siteCode}/topics/{id}/schedule")
	public TopicResponse cancelSchedule(@PathVariable String siteCode,@PathVariable long id,@RequestParam long expectedVersion,Authentication auth) { return mapper.response(topics.cancelSchedule(siteCode,actor(auth),id,expectedVersion)); }
	@GetMapping("/api/admin/sites/{siteCode}/topic-reviews")
	public PageResponse<TopicResponse> reviewQueue(@PathVariable String siteCode,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="20") @Min(1) @Max(100) int size,Authentication auth) {
		TopicRepository.TopicPage result=topics.reviewQueue(siteCode,actor(auth),page,size); return PageResponse.of(result.items().stream().map(item->mapper.response(topics.get(siteCode,actor(auth),item.topic().id()))).toList(),result.total(),page,size);
	}
	@GetMapping("/api/admin/sites/{siteCode}/topics/{id}/records")
	public Object records(@PathVariable String siteCode,@PathVariable long id,Authentication auth) { return topics.records(siteCode,actor(auth),id); }
	@GetMapping("/api/admin/sites/{siteCode}/topics/{id}/diff")
	public TopicDiff diff(@PathVariable String siteCode,@PathVariable long id,Authentication auth) { return topics.diff(siteCode,actor(auth),id); }
	private long actor(Authentication auth) { return account.requireAccountBehind(auth).id(); }
}
