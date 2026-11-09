package cn.tripcrm.cms.server.support;


import cn.tripcrm.cms.server.application.staff.SuperAdminBootstrap;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.extension.*;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class MethodLevelIsolationExtension implements 
        BeforeAllCallback, 
        AfterAllCallback, 
        BeforeEachCallback, 
        AfterEachCallback {

    // 记录测试类级别的 Template Schema
    private static final Map<Class<?>, String> TEMPLATE_SCHEMA_REGISTRY = new ConcurrentHashMap<>();
    
    // 记录具体测试方法级别的专属 Schema 与 Redis 前缀
    private static final Map<Method, IsolationMeta> METHOD_METADATA_REGISTRY = new ConcurrentHashMap<>();

    private static final AtomicLong SITE_ID_BLOCKS = new AtomicLong();
    private static final long SITE_ID_BLOCK_SIZE = 1_000_000L;

    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
        Class<?> testClass = context.getRequiredTestClass();
        String templateSchema = "tpl_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        TEMPLATE_SCHEMA_REGISTRY.put(testClass, templateSchema);

        ApplicationContext springContext = SpringExtension.getApplicationContext(context);
        DataSource dataSource = springContext.getBean(DataSource.class);

        // 1. 初始化基准 Template Schema
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE SCHEMA " + templateSchema);
        }

        // 2. 仅在模板 Schema 上执行一次 Flyway 结构迁移
        Flyway.configure()
                .dataSource(dataSource)
                .schemas(templateSchema)
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load()
                .migrate();
    }

    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        Method testMethod = context.getRequiredTestMethod();
        Class<?> testClass = context.getRequiredTestClass();
        String templateSchema = TEMPLATE_SCHEMA_REGISTRY.get(testClass);

        String uniqueId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String methodSchema = "m_" + uniqueId;
        String redisNamespace = "ns_m_" + uniqueId;

        IsolationMeta meta = new IsolationMeta(methodSchema, redisNamespace);
        METHOD_METADATA_REGISTRY.put(testMethod, meta);

        // 绑定到当前测试方法的工作线程
        TestIsolationContext.setSchema(methodSchema);
        TestIsolationContext.setRedisNamespace(redisNamespace);

        ApplicationContext springContext = SpringExtension.getApplicationContext(context);
        DataSource dataSource = springContext.getBean(DataSource.class);

        // 3. 毫秒级克隆结构（PostgreSQL 快速复刻空表结构）
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE SCHEMA " + methodSchema);

            // 查询模板下的所有基表并克隆结构与约束
            String queryTables = """
                SELECT table_name 
                FROM information_schema.tables 
                WHERE table_schema = '%s' AND table_type = 'BASE TABLE'
            """.formatted(templateSchema);

            List<String> tables = new ArrayList<>();
            try (ResultSet rs = stmt.executeQuery(queryTables)) {
                while (rs.next()) {
                    tables.add(rs.getString("table_name"));
                }
            }

            for (String table : tables) {
                // LIKE ... INCLUDING ALL 能够同时完整复制自增列配置、默认值与索引
                stmt.execute(String.format(
                        "CREATE TABLE \"%s\".\"%s\" (LIKE \"%s\".\"%s\" INCLUDING ALL)",
                        methodSchema, table, templateSchema, table
                ));
            }

            // 种子数据（V5 写入的 role_permission）只在模板中，LIKE 不复制数据行
            stmt.execute(String.format(
                    "INSERT INTO \"%s\".\"role_permission\" (role, permission) SELECT role, permission FROM \"%s\".\"role_permission\"",
                    methodSchema, templateSchema));

            // 复制 Flyway 迁移历史，以便嵌套启动的应用连接时识别已迁移状态
            stmt.execute(String.format(
                    "INSERT INTO \"%s\".\"flyway_schema_history\" SELECT * FROM \"%s\".\"flyway_schema_history\"",
                    methodSchema, templateSchema));

            // 站点 ID 在每个 Schema 中都从 1 开始，但站点配置缓存是进程级、按 siteId 作键的；
            // 并行执行的测试若共用相同 siteId，会读到彼此的配置。为每个方法 Schema 分配独立的 ID 段。
            stmt.execute(String.format(
                    "ALTER TABLE \"%s\".\"site\" ALTER COLUMN \"id\" RESTART WITH %d",
                    methodSchema, SITE_ID_BLOCKS.incrementAndGet() * SITE_ID_BLOCK_SIZE));

            restoreIndexNames(stmt, templateSchema, methodSchema);
        }

        // 超管在应用启动时只写入 public，方法 Schema 需同样出生一份，否则登录返回 401
        springContext.getBean(SuperAdminBootstrap.class).provision();
    }

    @Override
    public void afterEach(ExtensionContext context) {
        Method testMethod = context.getRequiredTestMethod();
        IsolationMeta meta = METHOD_METADATA_REGISTRY.remove(testMethod);

        if (meta == null) {
            TestIsolationContext.clear();
            return;
        }

        ApplicationContext springContext = SpringExtension.getApplicationContext(context);
        TestIsolationUtils.cleanupIsolation(springContext, meta);
    }

    @Override
    public void afterAll(ExtensionContext context) throws Exception {
        Class<?> testClass = context.getRequiredTestClass();
        String templateSchema = TEMPLATE_SCHEMA_REGISTRY.remove(testClass);

        if (templateSchema != null) {
            ApplicationContext springContext = SpringExtension.getApplicationContext(context);
            DataSource dataSource = springContext.getBean(DataSource.class);
            TestIsolationUtils.dropSchema(dataSource, templateSchema);
        }
    }

    /**
     * LIKE ... INCLUDING ALL 会为克隆出的索引重新生成名字（例如 article_site_id_slug_idx），
     * 而生产代码按模板中的索引名（uq_article_slug_active）识别唯一冲突。
     * 这里按索引定义（去掉名字与 Schema 限定）匹配，并把克隆索引改回模板中的名字。
     */
    private static void restoreIndexNames(Statement stmt, String templateSchema, String methodSchema)
            throws SQLException {
        Map<String, String> templateNameByDefinition = new HashMap<>();
        for (Map.Entry<String, String> index : indexDefinitions(stmt, templateSchema).entrySet()) {
            templateNameByDefinition.put(definitionOf(index.getValue(), templateSchema), index.getKey());
        }
        for (Map.Entry<String, String> index : indexDefinitions(stmt, methodSchema).entrySet()) {
            String templateName = templateNameByDefinition.get(definitionOf(index.getValue(), methodSchema));
            if (templateName != null && !templateName.equals(index.getKey())) {
                stmt.execute(String.format("ALTER INDEX \"%s\".\"%s\" RENAME TO \"%s\"",
                        methodSchema, index.getKey(), templateName));
            }
        }
    }

    private static Map<String, String> indexDefinitions(Statement stmt, String schema) throws SQLException {
        Map<String, String> definitions = new LinkedHashMap<>();
        try (ResultSet rs = stmt.executeQuery(
                "SELECT indexname, indexdef FROM pg_indexes WHERE schemaname = '%s'".formatted(schema))) {
            while (rs.next()) {
                definitions.put(rs.getString("indexname"), rs.getString("indexdef"));
            }
        }
        return definitions;
    }

    /** 索引定义形如 CREATE UNIQUE INDEX name ON schema.table USING ...，返回去掉名字与 Schema 后的部分。 */
    private static String definitionOf(String indexDef, String schema) {
        int on = indexDef.indexOf(" ON ");
        return indexDef.substring(on + 4).replace(schema + ".", "");
    }
}
