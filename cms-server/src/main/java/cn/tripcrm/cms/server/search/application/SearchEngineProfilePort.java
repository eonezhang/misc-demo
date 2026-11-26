package cn.tripcrm.cms.server.search.application;

import java.util.Optional;

public interface SearchEngineProfilePort {

	Optional<SearchEngineContext> findEnabled(String engineCode, String siteCode);
}
