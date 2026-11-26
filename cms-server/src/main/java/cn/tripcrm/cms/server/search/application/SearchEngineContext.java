package cn.tripcrm.cms.server.search.application;

import java.util.Map;
import java.util.Objects;

public final class SearchEngineContext {

	private final String engineCode;
	private final String siteCode;
	private final Map<String, String> settings;

	public SearchEngineContext(String engineCode, String siteCode, Map<String, String> settings) {
		this.engineCode = requiredText(engineCode, "engineCode");
		this.siteCode = requiredText(siteCode, "siteCode");
		this.settings = Map.copyOf(Objects.requireNonNull(settings, "settings"));
	}

	public String engineCode() {
		return engineCode;
	}

	public String siteCode() {
		return siteCode;
	}

	public String require(String key) {
		String value = settings.get(key);
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("search engine " + engineCode + " requires setting " + key);
		}
		return value;
	}

	public String valueOr(String key, String defaultValue) {
		String value = settings.get(key);
		return value == null || value.isBlank() ? defaultValue : value;
	}

	@Override
	public String toString() {
		return "SearchEngineContext{engineCode=" + engineCode + ", siteCode=" + siteCode + ", settings=[redacted]}";
	}

	private static String requiredText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(field + " must not be blank");
		}
		return value;
	}
}
