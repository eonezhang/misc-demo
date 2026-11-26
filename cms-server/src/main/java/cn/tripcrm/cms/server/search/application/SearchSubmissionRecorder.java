package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchSubmissionRecorder {

	private final SearchEngineRegistry engines;
	private final SearchEngineProfilePort profiles;
	private final SearchSubmissionOutboxPort outbox;

	public SearchSubmissionRecorder(SearchEngineRegistry engines, SearchEngineProfilePort profiles,
			SearchSubmissionOutboxPort outbox) {
		this.engines = engines;
		this.profiles = profiles;
		this.outbox = outbox;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void record(SearchSubmissionIntent intent) {
		for (SearchEngineAdapter adapter : engines.supporting(intent.changeType())) {
			if (profiles.findEnabled(adapter.engineCode(), intent.siteCode()).isPresent()) {
				outbox.append(intent, adapter.engineCode());
			}
		}
	}
}
