package cn.tripcrm.cms.server.rbac.infrastructure.persistence;

import cn.tripcrm.cms.server.rbac.domain.repository.DefaultRoleRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DefaultRoleRepositoryAdapter implements DefaultRoleRepository {

	private final JdbcTemplate jdbc;

	public DefaultRoleRepositoryAdapter(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void createForSite(long siteId) {
		jdbc.update("""
				insert into rbac_role (site_id, code, name, built_in)
				select ?, roles.code, roles.code, true
				from (values ('EDITOR'), ('AUDITOR'), ('ADMIN')) as roles(code)
				""", siteId);
		jdbc.update("""
				insert into rbac_role_permission (role_id, permission)
				select role.id, template.permission
				from rbac_role role
				join rbac_role_template_permission template on template.role_code = role.code
				where role.site_id = ?
				""", siteId);
	}

	@Override
	public void assignToMember(long siteId, long membershipId, String roleCode) {
		int inserted = jdbc.update("""
				insert into rbac_membership_role (site_id, membership_id, role_id)
				select site_id, ?, id from rbac_role where site_id = ? and code = ? and built_in = true
				""", membershipId, siteId, roleCode);
		if (inserted != 1) {
			throw new IllegalStateException("missing built-in role " + roleCode + " for site " + siteId);
		}
	}
}