package cn.tripcrm.cms.server.infrastructure.persistence.homepage;

import cn.tripcrm.cms.server.domain.homepage.HomepageModule;
import cn.tripcrm.cms.server.domain.homepage.HomepageModuleType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/**
 * 首页模块列表 ↔ JSON 文本。类型字段由 {@link HomepageModuleType} 裁定，
 * 解码时按类型还原到对应的封闭记录，未知类型说明库里的数据已损坏。
 */
@Component
class HomepageLayoutCodec {

	private final ObjectMapper json;

	HomepageLayoutCodec(ObjectMapper json) {
		this.json = json;
	}

	String encode(List<HomepageModule> modules) {
		List<ModuleJson> payload = modules.stream().map(HomepageLayoutCodec::toJson).toList();
		try {
			return json.writeValueAsString(payload);
		} catch (JacksonException failure) {
			throw new IllegalStateException("a homepage layout could not be encoded", failure);
		}
	}

	List<HomepageModule> decode(String raw) {
		try {
			List<ModuleJson> payload = json.readValue(raw, new TypeReference<List<ModuleJson>>() {
			});
			List<HomepageModule> modules = new ArrayList<>();
			for (ModuleJson module : payload) {
				modules.add(toDomain(module));
			}
			return List.copyOf(modules);
		} catch (JacksonException failure) {
			throw new IllegalStateException("a stored homepage layout is not valid JSON", failure);
		}
	}

	private static ModuleJson toJson(HomepageModule module) {
		return switch (module) {
			case HomepageModule.Latest latest -> new ModuleJson("LATEST", latest.size(),
					latest.columnId(), null, null);
			case HomepageModule.Column column -> new ModuleJson("COLUMN", column.size(),
					column.columnId(), column.includeChildren(), null);
			case HomepageModule.Featured featured -> new ModuleJson("FEATURED", featured.size(), null,
					null, featured.articles().stream()
							.map(item -> new ItemJson(item.articleId(), item.banner())).toList());
		};
	}

	private static HomepageModule toDomain(ModuleJson module) {
		HomepageModuleType type;
		try {
			type = HomepageModuleType.valueOf(module.type());
		} catch (IllegalArgumentException | NullPointerException unknown) {
			throw new IllegalStateException("stored homepage module type is unknown: " + module.type(),
					unknown);
		}
		return switch (type) {
			case LATEST -> new HomepageModule.Latest(module.size(), module.columnId());
			case COLUMN -> new HomepageModule.Column(module.columnId(), module.size(),
					Boolean.TRUE.equals(module.includeChildren()));
			case FEATURED -> new HomepageModule.Featured(
					module.items() == null ? List.of() : module.items().stream()
							.map(item -> new HomepageModule.FeaturedItem(item.articleId(),
									Boolean.TRUE.equals(item.banner())))
							.toList());
		};
	}

	private record ModuleJson(String type, Integer size, Long columnId, Boolean includeChildren,
			List<ItemJson> items) {
	}

	private record ItemJson(Long articleId, Boolean banner) {
	}
}
