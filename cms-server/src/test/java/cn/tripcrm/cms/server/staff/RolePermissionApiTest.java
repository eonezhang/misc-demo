package cn.tripcrm.cms.server.staff;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.rbac.domain.PermissionGrantPolicy;
import cn.tripcrm.cms.server.rbac.domain.Role;
import cn.tripcrm.cms.server.rbac.domain.error.RbacErrorCode;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleAssignmentRepository;
import cn.tripcrm.cms.server.rbac.domain.repository.RoleRepository;
import cn.tripcrm.cms.server.rbac.domain.Permission;
import cn.tripcrm.cms.server.staff.domain.PasswordHasher;
import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import cn.tripcrm.cms.server.support.TestIsolationContext;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 工单 04：全局角色到权限映射可编辑、三个内置角色不可删除，接口鉴权只看 Permission 不看 Role 名；
 * /me 返回账号在所有站点上的角色与权限。
 */
class RolePermissionApiTest extends HttpApiSeamTest {

	private static final String NEWS = "rbac-news";
	private static final String EDITOR_USERNAME = "rbac-editor";
	private static final String SITE_ADMIN_USERNAME = "rbac-site-admin";
	private static final String MEMBER_PASSWORD = "MemberPassword123";

	private static final List<String> EDITOR_SEED = List.of(
			"article:create", "article:update", "article:submit", "article:withdrawSubmission",
			"article:readAny", "tag:attach", "media:upload", "media:readAny",
			"revision:readHistory", "reviewRecord:read",
			"wechat:read", "wechat:sync", "wechat:import",
			"topic:create", "topic:update", "topic:submit", "topic:withdrawSubmission",
			"topic:readAny", "topic:readHistory");
	private static final List<String> AUDITOR_SEED = List.of(
			"article:readAny", "article:approve", "article:reject", "article:withdraw",
			"article:cancelScheduledPublication", "media:readAny", "revision:readHistory",
			"reviewRecord:read", "wechat:read", "wechat:publish",
			"topic:readAny", "topic:approve", "topic:reject", "topic:withdraw",
			"topic:cancelScheduledPublication", "topic:readHistory");
	private static final List<String> ADMIN_SEED = List.of(
			"article:withdraw", "article:delete", "article:readAny", "column:manage",
			"siteConfig:manage", "staffAccount:manage", "tag:rename", "tag:merge",
			"tag:deactivate", "tag:delete", "media:delete", "media:upload", "reviewRecord:read",
			"wechat:read", "wechat:sync", "wechat:publish", "wechat:import", "wechat:accountManage",
			"topic:readAny", "topic:delete", "topic:withdraw");

	@Autowired
	private PasswordHasher passwordHasher;
	@Autowired
	private RoleRepository siteRoles;
	@Autowired
	private RoleAssignmentRepository roleAssignments;
	@Autowired
	private cn.tripcrm.cms.server.rbac.application.RoleAdministration siteRoleAdministration;
	@Autowired
	private cn.tripcrm.cms.server.rbac.application.RoleAssignmentService roleAssignmentService;
	@Autowired
	private PlatformTransactionManager transactions;

	@Test
	void concurrentPermissionRevocationPreventsStaleRoleAssignments() throws Exception {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, SITE_ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, NEWS);
		long adminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				SITE_ADMIN_USERNAME);
		long editorId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				EDITOR_USERNAME);
		long superAdminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				BOOTSTRAP_USERNAME);
		long adminRoleId = siteRoleId(NEWS, "ADMIN");
		Role grantable = siteRoleAdministration.create(NEWS, superAdminId, "WITHDRAWER", "Withdrawer",
				Set.of(Permission.ARTICLE_WITHDRAW), "127.0.0.1");
		CountDownLatch locked = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		var executor = Executors.newVirtualThreadPerTaskExecutor();
		Future<?> revocation = null;
		Future<Boolean> assignment = null;
		try {
			revocation = executor.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(status -> {
				siteRoles.lockSite(siteId);
				locked.countDown();
				try {
					if (!release.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("release timed out");
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException(exception);
				}
				Role admin = siteRoles.findById(siteId, adminRoleId).orElseThrow();
				Set<Permission> remaining = new java.util.HashSet<>(admin.permissions());
				remaining.remove(Permission.STAFF_ACCOUNT_MANAGE);
				siteRoles.update(admin.change(admin.name(), remaining, new PermissionGrantPolicy(Set.of(), true)));
			}));
			assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
			assignment = executor.submit(() -> {
				try {
					roleAssignmentService.replace(NEWS, adminId, editorId, 0, Set.of(grantable.id()), "127.0.0.1");
					return false;
				} catch (BusinessException exception) {
					return exception.is(cn.tripcrm.cms.server.common.error.CommonErrorCode.FORBIDDEN);
				}
			});
			Future<Boolean> pending = assignment;
			assertThatThrownBy(() -> pending.get(250, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
			release.countDown();
			revocation.get(5, TimeUnit.SECONDS);
			assertThat(assignment.get(5, TimeUnit.SECONDS)).isTrue();
		} finally {
			release.countDown();
			if (revocation != null) revocation.cancel(true);
			if (assignment != null) assignment.cancel(true);
			executor.close();
		}
	}

	@Test
	void permissionCatalogListsOnlyGrantableSitePermissions() throws IOException, InterruptedException {
		loginAsSuperAdmin();
		List<Map<String, Object>> permissions = jsonArrayOf(get("/api/admin/permissions"));
		assertThat(permissions).extracting(entry -> entry.get("code"))
				.contains("role:manage", "article:approve")
				.doesNotContain("site:create", "site:disable", "siteMembership:manage");
		assertThat(permissions).anySatisfy(entry -> assertThat(entry)
				.containsEntry("code", "role:manage").containsEntry("group", "role")
				.containsEntry("label", "管理站点角色"));
	}

	@Test
	void siteRoleHttpEndpointsManageAssignmentsAndRejectCrossSiteRoles() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		createSite("rbac-other", "Other");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		long editorId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				EDITOR_USERNAME);
		String rolesPath = "/api/admin/sites/" + NEWS + "/roles";
		HttpResponse<String> created = postJson(rolesPath,
				"{\"code\":\"CUSTOM\",\"name\":\"Custom\",\"permissions\":[\"article:approve\",\"siteConfig:manage\"]}");
		assertThat(created.statusCode()).isEqualTo(201);
		long roleId = ((Number) jsonOf(created).get("id")).longValue();
		long editorRoleId = siteRoleId(NEWS, "EDITOR");
		long otherRoleId = ((Number) jsonArrayOf(get("/api/admin/sites/rbac-other/roles")).getFirst().get("id"))
				.longValue();
		String assignmentsPath = "/api/admin/sites/" + NEWS + "/members/" + editorId + "/roles";
		HttpResponse<String> invalidVersion = putJson(assignmentsPath, "{\"expectedVersion\":-1,\"roleIds\":[]}");
		assertThat(invalidVersion.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(invalidVersion))).containsEntry("expectedVersion", "EXPECTED_VERSION_NON_NEGATIVE");
		assertThat(putJson(assignmentsPath,
				"{\"expectedVersion\":0,\"roleIds\":[" + otherRoleId + "]}").statusCode()).isEqualTo(404);
		HttpResponse<String> assigned = putJson(assignmentsPath,
				"{\"expectedVersion\":0,\"roleIds\":[" + editorRoleId + "," + roleId + "]}");
		assertThat(assigned.statusCode()).isEqualTo(200);
		assertThat(jsonOf(assigned)).containsEntry("version", 1);
		assertThat(putJson(assignmentsPath,
				"{\"expectedVersion\":0,\"roleIds\":[]}").statusCode()).isEqualTo(409);
		login(EDITOR_USERNAME);
		Map<String, Object> identity = siteRoleOf(jsonOf(get("/api/admin/me")), NEWS);
		assertThat(stringListOf(identity, "permissions"))
				.contains("article:approve", "article:create");
		assertThat(stringListOf(identity, "roles")).containsExactlyInAnyOrder("EDITOR", "CUSTOM");
		assertThat(putJson(configPath(NEWS) + "/tagline", updateJson(0, "\"updated\"")).statusCode())
				.isEqualTo(200);
		assertThat(get(rolesPath).statusCode()).isEqualTo(403);
		assertThat(get("/api/admin/sites/rbac-other/roles").statusCode()).isEqualTo(404);
		loginAsSuperAdmin();
		assertThat(putJson(assignmentsPath, "{\"expectedVersion\":1,\"roleIds\":[" + roleId + "]}")
				.statusCode()).isEqualTo(200);
		login(EDITOR_USERNAME);
		assertThat(stringListOf(siteRoleOf(jsonOf(get("/api/admin/me")), NEWS), "permissions"))
				.contains("article:approve").doesNotContain("article:create");
		loginAsSuperAdmin();
		assertThat(putJson(assignmentsPath, "{\"expectedVersion\":2,\"roleIds\":[]}").statusCode()).isEqualTo(200);
		login(EDITOR_USERNAME);
		Map<String, Object> noRoles = siteRoleOf(jsonOf(get("/api/admin/me")), NEWS);
		assertThat(stringListOf(noRoles, "roles")).isEmpty();
		assertThat(stringListOf(noRoles, "permissions")).isEmpty();
		assertThat(get(configPath(NEWS)).statusCode()).isEqualTo(200);
		assertThat(putJson(configPath(NEWS) + "/tagline", updateJson(1, "\"denied\"")).statusCode())
				.isEqualTo(403);
	}

	@Test
	void memberRoleChangesCannotGrantPermissionsAboveTheActor() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, SITE_ADMIN_USERNAME, "ADMIN");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, NEWS);
		long adminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				SITE_ADMIN_USERNAME);
		long editorId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				EDITOR_USERNAME);
		long superAdminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				BOOTSTRAP_USERNAME);
		long adminMembership = roleAssignments.findByAccount(siteId, adminId).orElseThrow().membershipId();
		long adminRole = siteRoles.findAll(siteId).stream().filter(role -> role.code().equals("ADMIN"))
				.findFirst().orElseThrow().id();
		long auditorRole = siteRoles.findAll(siteId).stream().filter(role -> role.code().equals("AUDITOR"))
				.findFirst().orElseThrow().id();
		new TransactionTemplate(transactions).executeWithoutResult(
				status -> roleAssignments.replace(siteId, adminMembership, 0, Set.of(adminRole)));
		assertThatThrownBy(() -> roleAssignmentService.replace(NEWS, adminId, editorId, 0,
				Set.of(auditorRole), "127.0.0.1"))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(cn.tripcrm.cms.server.common.error.CommonErrorCode.FORBIDDEN)).isTrue());
		assertThat(roleAssignmentService.replace(NEWS, superAdminId, editorId, 0, Set.of(auditorRole),
				"127.0.0.1").roleIds()).containsExactly(auditorRole);
		assertThat(jdbc.queryForObject("select detail from staff_audit_log where event_type = 'RBAC_ASSIGNMENT_CHANGED'",
				String.class)).contains(NEWS, "before", "after", String.valueOf(auditorRole));
	}

	@Test
	void siteRoleAdministrationRejectsEscalationAndAuditsChanges() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, SITE_ADMIN_USERNAME, "ADMIN");
		long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, NEWS);
		long adminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				SITE_ADMIN_USERNAME);
		long superAdminId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				BOOTSTRAP_USERNAME);
		long membershipId = jdbc.queryForObject("select id from site_membership where site_id = ? and staff_account_id = ?",
				Long.class, siteId, adminId);
		long adminRoleId = siteRoles.findAll(siteId).stream().filter(role -> role.code().equals("ADMIN"))
				.findFirst().orElseThrow().id();
		new TransactionTemplate(transactions).executeWithoutResult(
				status -> roleAssignments.replace(siteId, membershipId, 0, Set.of(adminRoleId)));

		assertThatThrownBy(() -> siteRoleAdministration.create(NEWS, adminId, "REVIEWER", "Reviewer",
				Set.of(Permission.ARTICLE_APPROVE), "127.0.0.1"))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(cn.tripcrm.cms.server.common.error.CommonErrorCode.FORBIDDEN)).isTrue());
		Role created = siteRoleAdministration.create(NEWS, superAdminId, "REVIEWER", "Reviewer",
				Set.of(Permission.ARTICLE_APPROVE), "127.0.0.1");
		Role updated = siteRoleAdministration.update(NEWS, adminId, created.id(), created.version(), "Review",
				Set.of(Permission.ARTICLE_APPROVE, Permission.ARTICLE_WITHDRAW), "127.0.0.1");
		assertThat(updated.permissions()).containsExactlyInAnyOrder(Permission.ARTICLE_APPROVE, Permission.ARTICLE_WITHDRAW);
		String detail = jdbc.queryForObject("select detail from staff_audit_log where event_type = 'RBAC_ROLE_UPDATED'",
				String.class);
		assertThat(detail).contains(NEWS, "REVIEWER", "article:approve", "article:withdraw", "before", "after");
	}

	@Test
	void memberPermissionsAreTheUnionOfAssignedSiteRoles() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, NEWS);
		long membershipId = jdbc.queryForObject("select id from site_membership where site_id = ?", Long.class, siteId);
		long accountId = jdbc.queryForObject("select staff_account_id from site_membership where id = ?", Long.class,
				membershipId);
		Set<Long> roleIds = siteRoles.findAll(siteId).stream().filter(role -> !role.code().equals("ADMIN"))
				.map(Role::id).collect(java.util.stream.Collectors.toSet());
		TransactionTemplate transaction = new TransactionTemplate(transactions);
		transaction.executeWithoutResult(status -> roleAssignments.replace(siteId, membershipId, 0, roleIds));
		assertThat(roleAssignments.roleIdsOf(siteId, membershipId)).containsExactlyInAnyOrderElementsOf(roleIds);
		assertThat(roleAssignments.findByAccount(siteId, accountId)).get().satisfies(assignments -> {
			assertThat(assignments.membershipId()).isEqualTo(membershipId);
			assertThat(assignments.version()).isEqualTo(1);
			assertThat(assignments.roleIds()).containsExactlyInAnyOrderElementsOf(roleIds);
		});
		assertThat(roleAssignments.permissionsOf(siteId, accountId))
				.contains(Permission.ARTICLE_CREATE, Permission.ARTICLE_APPROVE)
				.doesNotContain(Permission.ROLE_MANAGE);
		assertThatThrownBy(() -> transaction.executeWithoutResult(
				status -> roleAssignments.replace(siteId, membershipId, 0, Set.of())))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(RbacErrorCode.RBAC_MEMBERSHIP_VERSION_CONFLICT)).isTrue());
		transaction.executeWithoutResult(status -> roleAssignments.replace(siteId, membershipId, 1, Set.of()));
		assertThat(roleAssignments.permissionsOf(siteId, accountId)).isEmpty();
	}

	@Test
	void siteRolesPersistEmptyPermissionsAndRejectStaleUpdates() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, NEWS);
		PermissionGrantPolicy platformAdmin = new PermissionGrantPolicy(Set.of(), true);
		TransactionTemplate transaction = new TransactionTemplate(transactions);
		Role created = transaction.execute(status -> siteRoles.create(Role.create(siteId, "CUSTOM", "Custom",
				Set.of(), platformAdmin)));
		assertThat(created.permissions()).isEmpty();
		Role changed = transaction.execute(status -> siteRoles.update(created.change("Changed",
				Set.of(Permission.ARTICLE_APPROVE), platformAdmin)));
		assertThat(changed.version()).isEqualTo(1);
		assertThat(changed.permissions()).containsExactly(Permission.ARTICLE_APPROVE);
		assertThatThrownBy(() -> transaction.execute(status -> siteRoles.update(created.change("Stale",
				Set.of(), platformAdmin))))
				.isInstanceOfSatisfying(BusinessException.class,
						exception -> assertThat(exception.is(RbacErrorCode.RBAC_ROLE_VERSION_CONFLICT)).isTrue());
		assertThat(siteRoles.findById(siteId, created.id())).get().isEqualTo(changed);
	}

	@Test
	void migrationReseedsExistingSitesAndPreventsCrossSiteAssignments() {
		String schema = "rbac_migration_" + UUID.randomUUID().toString().replace("-", "");
		try {
			Flyway.configure().dataSource(jdbc.getDataSource()).schemas(schema).target("23")
					.locations("classpath:db/migration").load().migrate();
			jdbc.update("insert into " + schema + ".site (site_code, name, created_at) values ('first', 'First', now()), ('second', 'Second', now())");
			jdbc.update("insert into " + schema + ".staff_account (username, password_hash, created_at) values ('editor', 'hash', now())");
			jdbc.update("insert into " + schema + ".site_membership (site_id, staff_account_id, role, created_at) "
					+ "select site.id, account.id, 'EDITOR', now() from " + schema + ".site site cross join "
					+ schema + ".staff_account account where site.site_code = 'first'");
			jdbc.update("delete from " + schema + ".role_permission where role = 'EDITOR'");

			Flyway.configure().dataSource(jdbc.getDataSource()).schemas(schema)
					.locations("classpath:db/migration").load().migrate();

			assertThat(jdbc.queryForList("select permission.permission from " + schema + ".rbac_role_permission permission "
					+ "join " + schema + ".rbac_role role on role.id = permission.role_id "
					+ "join " + schema + ".site site on site.id = role.site_id "
					+ "where site.site_code = 'first' and role.code = 'EDITOR'", String.class))
					.containsExactlyInAnyOrderElementsOf(EDITOR_SEED);
			assertThat(jdbc.queryForObject("select count(*) from " + schema + ".rbac_membership_role assignment "
					+ "join " + schema + ".rbac_role role on role.id = assignment.role_id where role.code = 'EDITOR'",
					Integer.class)).isEqualTo(1);
			assertThatThrownBy(() -> jdbc.update("insert into " + schema + ".rbac_membership_role "
					+ "(site_id, membership_id, role_id) select membership.site_id, membership.id, role.id from "
					+ schema + ".site_membership membership cross join " + schema + ".rbac_role role "
					+ "join " + schema + ".site site on site.id = role.site_id "
					+ "where site.site_code = 'second' and role.code = 'EDITOR'"))
					.isInstanceOf(DataIntegrityViolationException.class);
			long siteId = jdbc.queryForObject("select id from " + schema + ".site where site_code = 'first'", Long.class);
			long customRoleId = jdbc.queryForObject("insert into " + schema + ".rbac_role "
					+ "(site_id, code, name, built_in) values (?, 'CUSTOM', 'Custom', false) returning id",
					Long.class, siteId);
			jdbc.update("insert into " + schema + ".rbac_membership_role (site_id, membership_id, role_id) "
					+ "select site_id, id, ? from " + schema + ".site_membership where site_id = ?", customRoleId, siteId);
			String previousSchema = TestIsolationContext.getSchema();
			try {
				TestIsolationContext.setSchema(schema);
				Role usedRole = siteRoles.findById(siteId, customRoleId).orElseThrow();
				assertThatThrownBy(() -> new TransactionTemplate(transactions).executeWithoutResult(
						status -> siteRoles.delete(usedRole)))
						.isInstanceOfSatisfying(BusinessException.class,
								exception -> assertThat(exception.is(RbacErrorCode.RBAC_ROLE_IN_USE)).isTrue());
			} finally {
				TestIsolationContext.setSchema(previousSchema);
			}
		} finally {
			jdbc.execute("drop schema if exists " + schema + " cascade");
		}
	}

	@Test
	void siteRoleTemplatesContainTheBuiltInPermissions() {
		assertThat(jdbc.queryForList("select permission from rbac_role_template_permission where role_code = 'EDITOR'",
				String.class)).containsExactlyInAnyOrderElementsOf(EDITOR_SEED);
		assertThat(jdbc.queryForList("select permission from rbac_role_template_permission where role_code = 'AUDITOR'",
				String.class)).containsExactlyInAnyOrderElementsOf(AUDITOR_SEED);
		assertThat(jdbc.queryForList("select permission from rbac_role_template_permission where role_code = 'ADMIN'",
				String.class)).containsExactlyInAnyOrderElementsOf(
					java.util.stream.Stream.concat(ADMIN_SEED.stream(), java.util.stream.Stream.of("role:manage")).toList());
	}

	@Test
	void theSeededMappingMatchesTheSpecificationForAllThreeBuiltInRoles() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");

		Map<String, List<String>> roles = rolesByRole(jsonArrayOf(get("/api/admin/sites/" + NEWS + "/roles")));

		assertThat(roles.keySet()).containsExactlyInAnyOrder("EDITOR", "AUDITOR", "ADMIN");
		assertThat(roles.get("EDITOR")).containsExactlyInAnyOrderElementsOf(EDITOR_SEED);
		assertThat(roles.get("AUDITOR")).containsExactlyInAnyOrderElementsOf(AUDITOR_SEED);
		assertThat(roles.get("ADMIN")).containsExactlyInAnyOrderElementsOf(
				java.util.stream.Stream.concat(ADMIN_SEED.stream(), java.util.stream.Stream.of("role:manage")).toList());
	}

	@Test
	void grantingSiteConfigManageToEditorLetsAnExistingEditorEndpointAcceptIt()
			throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");

		login(EDITOR_USERNAME);
		assertThat(putJson(configPath(NEWS) + "/tagline", updateJson(0, "\"before\""))
				.statusCode()).as("seed EDITOR does not hold siteConfig:manage").isEqualTo(403);

		loginAsSuperAdmin();
		List<String> editorPermissions = new java.util.ArrayList<>(EDITOR_SEED);
		editorPermissions.add("article:approve");
		editorPermissions.add("siteConfig:manage");
		long editorRoleId = siteRoleId(NEWS, "EDITOR");
		HttpResponse<String> edited = putJson("/api/admin/sites/" + NEWS + "/roles/" + editorRoleId,
				"{\"expectedVersion\":0,\"name\":\"EDITOR\",\"permissions\": " + jsonArray(editorPermissions) + "}");
		assertThat(edited.statusCode()).isEqualTo(200);
		assertThat(stringListOf(jsonOf(edited), "permissions"))
				.contains("article:approve", "siteConfig:manage");

		login(EDITOR_USERNAME);
		assertThat(stringListOf(jsonOf(get("/api/admin/me")), "permissions"))
				.as("the platform-level permission list stays platform-only")
				.doesNotContain("siteConfig:manage");
		Map<String, Object> newsRole = siteRoleOf(jsonOf(get("/api/admin/me")), NEWS);
		assertThat(newsRole).containsEntry("role", "EDITOR");
		assertThat(stringListOf(newsRole, "permissions"))
				.as("the edited mapping is visible to the account on its site")
				.contains("article:approve", "siteConfig:manage");

		assertThat(putJson(configPath(NEWS) + "/tagline", updateJson(0, "\"after\""))
				.statusCode()).as("authorization follows Permission, not the role name").isEqualTo(200);

		loginAsSuperAdmin();
		List<Map<String, Object>> events = itemsOf(jsonOf(get("/api/admin/audit-logs?page=0&size=100")));
		Map<String, Object> changed = events.stream()
				.filter(event -> "RBAC_ROLE_UPDATED".equals(event.get("eventType")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("role mapping edit was not audited: " + events));
		assertThat(changed).containsEntry("actorUsername", BOOTSTRAP_USERNAME);
		assertThat((String) changed.get("detail")).contains(NEWS, "EDITOR", "siteConfig:manage");
	}

	@Test
	void aSiteAdminCannotEditTheGlobalRoleMapping() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		addMember(NEWS, SITE_ADMIN_USERNAME, "ADMIN");

		login(SITE_ADMIN_USERNAME);
		HttpResponse<String> attempt = putJson("/api/admin/roles/EDITOR/permissions",
				"{\"permissions\": " + jsonArray(EDITOR_SEED) + "}");

		assertThat(attempt.statusCode()).as("全局映射接口已退役").isEqualTo(404);
	}

	@Test
	void builtInRolesCannotBeDeleted() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");

		assertThat(delete("/api/admin/sites/" + NEWS + "/roles/" + siteRoleId(NEWS, "EDITOR")
				+ "?expectedVersion=0").statusCode()).isEqualTo(409);
	}

	@Test
	void anUnknownOrPlatformExclusivePermissionIsRejectedWithAFieldLevelError()
			throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");

		HttpResponse<String> unknown = postJson("/api/admin/sites/" + NEWS + "/roles",
				"{\"code\":\"CUSTOM\",\"name\":\"Custom\",\"permissions\":[\"article:invent\"]}");
		assertThat(unknown.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(unknown))).containsEntry("permissions", "UNKNOWN_PERMISSION");

		HttpResponse<String> platformExclusive = postJson("/api/admin/sites/" + NEWS + "/roles",
				"{\"code\":\"CUSTOM\",\"name\":\"Custom\",\"permissions\":[\"site:create\"]}");
		assertThat(platformExclusive.statusCode()).isEqualTo(400);
		assertThat(fieldErrorsOf(jsonOf(platformExclusive)))
				.containsEntry("permissions", "PLATFORM_PERMISSION_NOT_GRANTABLE");
	}

	@Test
	void meListsEverySiteWithItsRoleAndPermissions() throws IOException, InterruptedException {
		createSite(NEWS, "RBAC News");
		createSite("rbac-travel", "RBAC Travel");
		addMember(NEWS, EDITOR_USERNAME, "EDITOR");
		addMember("rbac-travel", EDITOR_USERNAME, "AUDITOR");

		login(EDITOR_USERNAME);
		Map<String, Object> me = jsonOf(get("/api/admin/me"));

		assertThat(siteRoleOf(me, NEWS)).containsEntry("role", "EDITOR");
		assertThat(siteRoleOf(me, "rbac-travel")).containsEntry("role", "AUDITOR");
		assertThat(stringListOf(siteRoleOf(me, NEWS), "permissions"))
				.containsExactlyInAnyOrderElementsOf(EDITOR_SEED);
		assertThat(stringListOf(siteRoleOf(me, "rbac-travel"), "permissions"))
				.containsExactlyInAnyOrderElementsOf(AUDITOR_SEED);
	}

	private void createSite(String code, String name) throws IOException, InterruptedException {
		loginAsSuperAdmin();
		assertThat(postJson("/api/admin/sites",
				"{\"siteCode\":\"" + code + "\",\"name\":\"" + name + "\"}").statusCode()).isEqualTo(201);
	}

	private void loginAsSuperAdmin() throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(BOOTSTRAP_USERNAME, BOOTSTRAP_PASSWORD))
				.statusCode()).isEqualTo(200);
	}

	private long siteRoleId(String siteCode, String roleCode) {
		return jdbc.queryForObject("select role.id from rbac_role role join site on site.id = role.site_id "
				+ "where site.site_code = ? and role.code = ?", Long.class, siteCode, roleCode);
	}

	private void addMember(String siteCode, String username, String role) {
		jdbc.update("insert into staff_account (username, password_hash, enabled, created_at)"
				+ " values (?, ?, true, now()) on conflict (username) do nothing",
				username, passwordHasher.hash(MEMBER_PASSWORD));
		Long siteId = jdbc.queryForObject("select id from site where site_code = ?", Long.class, siteCode);
		Long accountId = jdbc.queryForObject("select id from staff_account where username = ?", Long.class,
				username);
		jdbc.update("insert into site_membership (site_id, staff_account_id, created_at)"
				+ " values (?, ?, now())", siteId, accountId);
		seedMembershipRole(siteId, accountId, role);
	}

	private void login(String username) throws IOException, InterruptedException {
		assertThat(postJson("/api/admin/login", loginBody(username, MEMBER_PASSWORD)).statusCode())
				.isEqualTo(200);
	}

	private String configPath(String siteCode) {
		return "/api/admin/sites/" + siteCode + "/config";
	}

	private String updateJson(long expectedVersion, String rawJsonValue) {
		return "{\"expectedVersion\":" + expectedVersion + ",\"value\":" + rawJsonValue + "}";
	}

	private List<String> sorted(List<String> values) {
		return values.stream().sorted().toList();
	}

	private String jsonArray(List<String> values) {
		return values.stream().map(value -> "\"" + value + "\"").collect(java.util.stream.Collectors.joining(",", "[", "]"));
	}

	@SuppressWarnings("unchecked")
	private Map<String, List<String>> rolesByRole(List<Map<String, Object>> roles) {
		Map<String, List<String>> byRole = new java.util.LinkedHashMap<>();
		for (Map<String, Object> role : roles) {
			byRole.put((String) role.get("code"), (List<String>) role.get("permissions"));
		}
		return byRole;
	}

	private Map<String, Object> siteRoleOf(Map<String, Object> me, String siteCode) throws IOException {
		return ((List<Map<String, Object>>) me.get("sites")).stream()
				.filter(site -> siteCode.equals(site.get("siteCode")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("no site " + siteCode + " in " + me));
	}

	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> itemsOf(Map<String, Object> page) {
		return (List<Map<String, Object>>) page.get("items");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> fieldErrorsOf(Map<String, Object> problem) {
		return (Map<String, Object>) problem.get("errors");
	}

}
