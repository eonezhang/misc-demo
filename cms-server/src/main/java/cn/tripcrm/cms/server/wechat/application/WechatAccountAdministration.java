package cn.tripcrm.cms.server.wechat.application;

import cn.tripcrm.cms.server.wechat.application.dto.WechatAccountView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatSettingsCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatVerificationView;
import cn.tripcrm.cms.server.wechat.application.port.WechatCredentialPort;
import cn.tripcrm.cms.server.wechat.application.support.WechatViewAssembler;
import cn.tripcrm.cms.server.wechat.application.error.WechatUpstreamException;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.common.security.SiteContextAuthorizer;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.staff.domain.Permission;
import cn.tripcrm.cms.server.wechat.domain.WechatAccount;
import cn.tripcrm.cms.server.wechat.domain.repository.WechatAccountRepository;
import cn.tripcrm.cms.server.wechat.domain.value.WechatCredential;
import cn.tripcrm.cms.server.wechat.domain.error.WechatErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** 公众号账号的读、非敏感设置编辑与凭证验证；密钥只在部署配置里。 */
@Service
public class WechatAccountAdministration {

	private final SiteContextAuthorizer authorizer;
	private final WechatAccountRepository accounts;
	private final WechatCredentialPort credentials;
	private final WechatQuotaService quotas;
	private final WechatTokenService tokens;
	private final WechatViewAssembler views;
	private final Clock clock;

	public WechatAccountAdministration(SiteContextAuthorizer authorizer, WechatAccountRepository accounts,
			WechatCredentialPort credentials, WechatQuotaService quotas, WechatTokenService tokens,
			WechatViewAssembler views, Clock clock) {
		this.authorizer = authorizer;
		this.accounts = accounts;
		this.credentials = credentials;
		this.quotas = quotas;
		this.tokens = tokens;
		this.views = views;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public WechatAccountView read(String siteCode, long actorId) {
		Site site = authorizer.requireMember(siteCode, actorId);
		WechatAccount account = accountOf(site);
		return views.account(site, account, credentials.find(site.id()), quotas.quota(site.id()));
	}

	@Transactional
	public WechatAccountView updateSettings(String siteCode, long actorId, WechatSettingsCommand command) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.WECHAT_ACCOUNT_MANAGE);
		WechatAccount current = ensureStored(site);
		Instant now = Instant.now(clock);
		WechatAccount revised = current.revise(command.enabled(), command.defaultAuthor(),
				command.commentEnabled(), command.onlyFansCanComment(), command.expectedVersion(), actorId, now);
		WechatAccount saved = accounts.update(revised, command.expectedVersion());
		return views.account(site, saved, credentials.find(site.id()), quotas.quota(site.id()));
	}

	/** 验证失败是结果而不是异常：返回 verified=false + 可操作的错误码，不回显微信原始报文。 */
	@Transactional
	public WechatVerificationView verify(String siteCode, long actorId) {
		Site site = authorizer.requirePermission(siteCode, actorId, Permission.WECHAT_ACCOUNT_MANAGE);
		WechatCredential credential = credentials.find(site.id())
				.orElseThrow(() -> new BusinessException(WechatErrorCode.WECHAT_ACCOUNT_NOT_CONFIGURED));
		Instant now = Instant.now(clock);
		try {
			tokens.refresh(credential);
			saveVerification(site, now, null);
			return new WechatVerificationView(true, now, null, null);
		} catch (WechatUpstreamException failure) {
			String code = failure.kind().errorCode().code();
			saveVerification(site, now, code);
			return new WechatVerificationView(false, now, code, failure.getMessage());
		}
	}

	private void saveVerification(Site site, Instant at, String errorCode) {
		WechatAccount current = ensureStored(site);
		accounts.updateVerification(current.markVerified(at, errorCode));
	}

	private WechatAccount accountOf(Site site) {
		return accounts.findBySiteId(site.id()).orElseGet(() ->
				WechatAccount.create(site.id(), Instant.now(clock)));
	}

	private WechatAccount ensureStored(Site site) {
		return accounts.findBySiteId(site.id()).orElseGet(() ->
				accounts.create(WechatAccount.create(site.id(), Instant.now(clock))));
	}
}
