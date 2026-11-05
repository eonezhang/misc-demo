package cn.tripcrm.cms.server.infrastructure.security;

import cn.tripcrm.cms.server.domain.staff.StaffAccount;
import cn.tripcrm.cms.server.domain.staff.StaffAccountRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 后台账号是唯一的登录身份来源；权限点直接作为 authority 进入会话。
 * 这里刻意不带上 enabled/disabled 判断：账号是否停用要在密码验过之后再看，
 * 否则错误码本身就成了用户名枚举。
 */
@Service
public class StaffAccountUserDetailsService implements UserDetailsService {

	private final StaffAccountRepository accounts;

	public StaffAccountUserDetailsService(StaffAccountRepository accounts) {
		this.accounts = accounts;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		StaffAccount account = accounts.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException("no such staff account"));
		return User.withUsername(account.username())
				.password(account.passwordHash())
				.authorities(authoritiesOf(account))
				.build();
	}

	private List<SimpleGrantedAuthority> authoritiesOf(StaffAccount account) {
		return account.permissionCodes().stream().map(SimpleGrantedAuthority::new).toList();
	}
}
