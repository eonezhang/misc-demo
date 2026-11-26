package cn.tripcrm.cms.server.search.application;

import cn.tripcrm.cms.server.search.domain.SearchChangeType;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class SearchEngineRegistry {

	private final Map<String, SearchEngineAdapter> adaptersByCode;

	public SearchEngineRegistry(List<SearchEngineAdapter> adapters) {
		Map<String, SearchEngineAdapter> registered = new LinkedHashMap<>();
		for (SearchEngineAdapter adapter : adapters) {
			String engineCode = adapter.engineCode();
			SearchEngineAdapter previous = registered.putIfAbsent(engineCode, adapter);
			if (previous != null) {
				throw new IllegalStateException("duplicate search engine adapter: " + engineCode);
			}
		}
		this.adaptersByCode = Map.copyOf(registered);
	}

	public List<SearchEngineAdapter> supporting(SearchChangeType changeType) {
		return adaptersByCode.values().stream()
				.filter(adapter -> adapter.supports(changeType))
				.toList();
	}

	public Optional<SearchEngineAdapter> find(String engineCode) {
		return Optional.ofNullable(adaptersByCode.get(engineCode));
	}
}
