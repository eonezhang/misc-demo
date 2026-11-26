package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import cn.tripcrm.cms.server.search.domain.SearchSubmissionIntent;
import cn.tripcrm.cms.server.search.domain.SubmissionResult;

public interface SearchEngineAdapter {

	String engineCode();

	default boolean supports(SearchChangeType changeType) {
		return true;
	}

	SubmissionResult submit(SearchSubmissionIntent intent, SearchEngineContext context);
}
