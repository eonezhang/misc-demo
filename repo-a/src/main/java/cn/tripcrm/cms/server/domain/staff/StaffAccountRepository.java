package cn.tripcrm.cms.server.domain.staff;

import java.util.List;
import java.util.Optional;

/** 出站端口：后台账号的存放处。 */
public interface StaffAccountRepository {

	boolean existsWithPlatformRole(PlatformRole role);

	Optional<StaffAccount> findByUsername(String username);

	Optional<StaffAccount> findById(Long id);

	List<StaffAccount> findAllById(List<Long> ids);

	StaffAccount save(StaffAccount account);
}
