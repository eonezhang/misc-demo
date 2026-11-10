package cn.tripcrm.cms.server.interfaces.rest.homepage;

import cn.tripcrm.cms.server.application.homepage.HomepageLayoutAdministration;
import cn.tripcrm.cms.server.application.homepage.HomepageLayoutCommand;
import cn.tripcrm.cms.server.application.security.CurrentStaffAccount;
import cn.tripcrm.cms.server.interfaces.rest.homepage.dto.HomepageLayoutResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页版式的后台端点：读要求本站成员（EDITOR / AUDITOR 只读），
 * 整版写入要求 siteConfig:manage（站点 ADMIN），非成员 404、无权限 403。
 */
@RestController
public class AdminHomepageController {

	private final HomepageLayoutAdministration layouts;
	private final CurrentStaffAccount currentStaffAccount;

	public AdminHomepageController(HomepageLayoutAdministration layouts,
			CurrentStaffAccount currentStaffAccount) {
		this.layouts = layouts;
		this.currentStaffAccount = currentStaffAccount;
	}

	@GetMapping("/api/admin/sites/{siteCode}/homepage")
	public HomepageLayoutResponse read(@PathVariable String siteCode, Authentication authentication) {
		return HomepageLayoutResponse.of(layouts.readAsMember(siteCode, actorId(authentication)));
	}

	@PutMapping("/api/admin/sites/{siteCode}/homepage")
	public HomepageLayoutResponse update(@PathVariable String siteCode,
			@RequestBody HomepageLayoutCommand command, Authentication authentication) {
		return HomepageLayoutResponse.of(layouts.update(siteCode, actorId(authentication), command));
	}

	private Long actorId(Authentication authentication) {
		return currentStaffAccount.requireAccountBehind(authentication).id();
	}
}
