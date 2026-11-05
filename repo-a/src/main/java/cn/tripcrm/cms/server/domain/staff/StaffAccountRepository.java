package cn.tripcrm.cms.server.domain.staff;

import java.util.List;
import java.util.Optional;

/** 出站端口：后台账号的存放处。 */
public interface StaffAccountRepository {

	boolean existsWithPlatformRole(PlatformRole role);

	Optional<StaffAccount> findByUsername(String username);

	Optional<StaffAccount> findById(Long id);

	List<StaffAccount> findAllById(List<Long> ids);

	List<StaffAccount> findAll();

	StaffAccount save(StaffAccount account);

	/**
	 * 条件更新：仅当库里的 version 等于 expectedVersion 时写入并 +1。
	 * 返回空表示别人先改过，调用方据 id 再读一次以给出对方的版本与修改人。
	 */
	Optional<StaffAccount> update(StaffAccount account, long expectedVersion);
}
