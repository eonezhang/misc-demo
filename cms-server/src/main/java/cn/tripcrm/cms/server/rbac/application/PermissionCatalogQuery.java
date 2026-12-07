package cn.tripcrm.cms.server.rbac.application;

import cn.tripcrm.cms.server.rbac.domain.Permission;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class PermissionCatalogQuery {

	private final MessageSource messages;

	public PermissionCatalogQuery(MessageSource messages) {
		this.messages = messages;
	}

	public List<PermissionEntry> list(Locale locale) {
		return Arrays.stream(Permission.values())
				.filter(permission -> !permission.platformExclusive())
				.map(permission -> new PermissionEntry(permission.code(),
						permission.code().substring(0, permission.code().indexOf(':')),
						messages.getMessage("permission." + permission.name(), null, locale)))
				.toList();
	}

	public record PermissionEntry(String code, String group, String label) {
	}
}