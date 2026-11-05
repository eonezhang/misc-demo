package cn.tripcrm.cms.server.domain.staff;

import java.util.Optional;

/** 出站端口：后台账号的存放处。 */
public interface StaffAccountRepository {

	boolean existsWithPlatformRole(PlatformRole role);

	Optional<StaffAccount> findByUsername(String username);

	StaffAccount save(StaffAccount account);
}
