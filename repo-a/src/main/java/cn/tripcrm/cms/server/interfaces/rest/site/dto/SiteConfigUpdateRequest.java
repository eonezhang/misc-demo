package cn.tripcrm.cms.server.interfaces.rest.site.dto;

import tools.jackson.databind.JsonNode;

/**
 * 单键更新：expectedVersion 是必填（用包装类型才能区分"没给"与 0），
 * value 先按 JSON 原样接收，再按键的类型断言。
 */
public record SiteConfigUpdateRequest(Long expectedVersion, JsonNode value) {
}
