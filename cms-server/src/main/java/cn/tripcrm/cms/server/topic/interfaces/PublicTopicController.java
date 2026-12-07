package cn.tripcrm.cms.server.topic.interfaces;

import cn.tripcrm.cms.server.common.interfaces.InvalidRequestCode;
import cn.tripcrm.cms.server.common.interfaces.dto.PageResponse;
import cn.tripcrm.cms.server.common.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.topic.application.PublicTopicQuery;
import cn.tripcrm.cms.server.topic.application.PublicTopicRenderer;
import cn.tripcrm.cms.server.topic.application.TopicPreview;
import cn.tripcrm.cms.server.topic.application.TopicService;
import cn.tripcrm.cms.server.topic.application.dto.PublicTopicView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@InvalidRequestCode("TOPIC_INVALID_DOCUMENT")
public class PublicTopicController {
	private final PublicTopicQuery publicTopics;
	private final TopicService topics;
	private final TopicWebMapper mapper;
	private final CurrentStaffAccount account;
	private final PublicTopicRenderer renderer;

	public PublicTopicController(PublicTopicQuery publicTopics, TopicService topics, TopicWebMapper mapper,
			CurrentStaffAccount account, PublicTopicRenderer renderer) {
		this.publicTopics = publicTopics;
		this.topics = topics;
		this.mapper = mapper;
		this.account = account;
		this.renderer = renderer;
	}

	@GetMapping("/api/public/sites/{siteCode}/topics/{slug}")
	public PublicTopicView detail(@PathVariable String siteCode, @PathVariable String slug) {
		return publicTopics.detail(slug);
	}

	@GetMapping("/api/public/sites/{siteCode}/topics")
	public PageResponse<PublicTopicView.Summary> list(@PathVariable String siteCode,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "100") @Min(1) @Max(100) int size) {
		return publicTopics.list(page, size);
	}

	@PostMapping("/api/admin/sites/{siteCode}/topics/{id}/preview")
	public ResponseEntity<PublicTopicView> preview(@PathVariable String siteCode, @PathVariable long id,
			@Valid @RequestBody TopicRequests.Save request, Authentication auth) {
		TopicPreview preview = topics.preview(siteCode, account.requireAccountBehind(auth).id(), id,
				mapper.command(request));
		return noCache(renderer.render(preview.site(), preview.topicId(), preview.slug(), null, preview.content()));
	}

	@GetMapping("/api/admin/sites/{siteCode}/topics/{id}/preview")
	public ResponseEntity<PublicTopicView> activePreview(@PathVariable String siteCode, @PathVariable long id,
			@RequestParam(defaultValue = "ACTIVE_REVISION") String source, Authentication auth) {
		if (!"ACTIVE_REVISION".equals(source)) throw new IllegalArgumentException("Unsupported preview source");
		TopicPreview preview = topics.contentForPreview(siteCode, account.requireAccountBehind(auth).id(), id);
		return noCache(renderer.render(preview.site(), preview.topicId(), preview.slug(), null, preview.content()));
	}

	private ResponseEntity<PublicTopicView> noCache(PublicTopicView content) {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.header("X-Robots-Tag", "noindex, nofollow").body(content);
	}
}
