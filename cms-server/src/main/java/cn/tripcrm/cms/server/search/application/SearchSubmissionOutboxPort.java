package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.search.domain.SearchSubmissionClaim;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionResolution;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public interface SearchSubmissionOutboxPort {

	void append(SearchSubmissionIntent intent, String engineCode);

	List<SearchSubmissionClaim> claimDue(Instant now, int limit, Duration leaseDuration);

	void complete(SearchSubmissionClaim claim, SubmissionResult result,
			SearchSubmissionResolution resolution, Instant completedAt);
}
