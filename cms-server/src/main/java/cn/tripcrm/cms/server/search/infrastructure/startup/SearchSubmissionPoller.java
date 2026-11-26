package cn.tripcrm.cms.server.search.infrastructure.startup;

import cn.tripcrm.cms.server.search.application.SearchSubmissionDispatcher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "cms.search-submission.polling-enabled", havingValue = "true", matchIfMissing = true)
public class SearchSubmissionPoller {

	private final SearchSubmissionDispatcher dispatcher;

	public SearchSubmissionPoller(SearchSubmissionDispatcher dispatcher) {
		this.dispatcher = dispatcher;
	}

	@Scheduled(fixedDelayString = "${cms.search-submission.poll-interval-ms:1000}",
			initialDelayString = "${cms.search-submission.poll-interval-ms:1000}")
	public void poll() {
		dispatcher.dispatchDue();
	}
}
