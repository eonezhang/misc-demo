package cn.tripcrm.cms.server.common;

import cn.tripcrm.cms.server.support.HttpApiSeamTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 表结构的唯一权威是 Flyway：应用不得建表（工单 01 验收项 7 / spec 验收清单第 10 条）。
 */
class SchemaOwnershipTest extends HttpApiSeamTest {

	private static final Pattern TABLE_DDL = Pattern.compile(
			"(create|drop)\\s+table\\s+(?:if\\s+(?:not\\s+)?exists\\s+)?([a-z_][a-z0-9_]*)",
			Pattern.CASE_INSENSITIVE);

	@Autowired
	private Environment environment;

	@Test
	void freshDatabaseIsMigratedFromEmptyByFlyway() {
		assertThat(tablesInSchema())
				.as("a brand-new database ends up with the bootstrap table, created by Flyway alone")
				.contains("staff_account");
	}

	@Test
	void everyTableInSchemaIsDeclaredByAFlywayMigration() throws IOException {
		Set<String> declared = tablesDeclaredByMigrations();
		assertThat(declared).as("migrations are the authority, so they must declare something").isNotEmpty();
		declared.add("flyway_schema_history");

		assertThat(tablesInSchema())
				.as("schema holds exactly what Flyway declares, nothing Hibernate invented")
				.containsExactlyInAnyOrderElementsOf(declared);
	}

	@Test
	void hibernateIsNeverAskedToTouchTheSchema() {
		assertThat(environment.getRequiredProperty("spring.jpa.hibernate.ddl-auto"))
				.as("update/validate would let Hibernate touch or judge tables Flyway owns")
				.isEqualTo("none");
	}

	private Set<String> tablesInSchema() {
		return new LinkedHashSet<>(jdbc.queryForList(
				"select table_name from information_schema.tables where table_schema = current_schema()",
				String.class));
	}

	private Set<String> tablesDeclaredByMigrations() throws IOException {
		Resource[] migrations = new PathMatchingResourcePatternResolver()
				.getResources("classpath*:db/migration/*.sql");
		Arrays.sort(migrations, Comparator.comparingInt(migration -> {
			String filename = migration.getFilename();
			return Integer.parseInt(filename.substring(1, filename.indexOf("__")));
		}));
		Set<String> tables = new LinkedHashSet<>();
		for (Resource migration : migrations) {
			String sql = new String(migration.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			Matcher matcher = TABLE_DDL.matcher(sql);
			while (matcher.find()) {
				if (matcher.group(1).equalsIgnoreCase("create")) {
					tables.add(matcher.group(2));
				} else {
					tables.remove(matcher.group(2));
				}
			}
		}
		return tables;
	}
}
