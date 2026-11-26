package cn.tripcrm.cms.server.search.infrastructure.config;

import cn.tripcrm.cms.server.search.application.SearchEngineContext;
import cn.tripcrm.cms.server.search.application.SearchEngineProfilePort;
import cn.tripcrm.cms.server.search.application.SearchSubmissionProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class ConfiguredSearchEngineProfile implements SearchEngineProfilePort {

	private static final String ALL_SITES = "*";

	private final SearchSubmissionProperties properties;

	public ConfiguredSearchEngineProfile(SearchSubmissionProperties properties) {
		this.properties = properties;
	}

	@Override
	public Optional<SearchEngineContext> findEnabled(String engineCode, String siteCode) {
		SearchSubmissionProperties.Engine engine = properties.engines().get(engineCode);
		if (engine == null || !engine.enabled()) {
			return Optional.empty();
		}
		SearchSubmissionProperties.Site site = engine.sites().get(siteCode);
		if (site == null) {
			site = engine.sites().get(ALL_SITES);
		}
		if (site == null || !site.enabled()) {
			return Optional.empty();
		}
		Map<String, String> settings = new LinkedHashMap<>(engine.settings());
		settings.putAll(site.settings());
		return Optional.of(new SearchEngineContext(engineCode, siteCode, settings));
	}
}
