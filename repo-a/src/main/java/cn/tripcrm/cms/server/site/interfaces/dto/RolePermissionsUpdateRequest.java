package cn.tripcrm.cms.server.site.interfaces.dto;

import java.util.List;

/** 整组替换：不做增量增删，编辑一次就是一份新的权限集合。 */
public record RolePermissionsUpdateRequest(List<String> permissions) {
}
