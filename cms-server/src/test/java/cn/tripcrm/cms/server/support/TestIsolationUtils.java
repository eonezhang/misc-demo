package cn.tripcrm.cms.server.support;

import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

/**
 * 测试环境隔离的通用工具类（Schema 与 Redis 命名空间清理）。
 */
public final class TestIsolationUtils {

    private TestIsolationUtils() {}

    public static void dropSchema(DataSource dataSource, String schemaName) {
        if (dataSource == null || schemaName == null) {
            return;
        }
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("DROP SCHEMA IF EXISTS " + schemaName + " CASCADE");
        } catch (Exception ignored) {
            // 防止偶发异常阻碍后续清理
        }
    }

    public static void cleanRedisNamespace(StringRedisTemplate redisTemplate, String redisNamespace) {
        if (redisTemplate == null || redisNamespace == null) {
            return;
        }
        try {
            Set<byte[]> keysToDelete = new HashSet<>();
            redisTemplate.execute((RedisCallback<Void>) connection -> {
                ScanOptions options = ScanOptions.scanOptions().match(redisNamespace + ":*").count(200).build();
                try (Cursor<byte[]> cursor = connection.keyCommands().scan(options)) {
                    while (cursor.hasNext()) {
                        keysToDelete.add(cursor.next());
                    }
                }
                if (!keysToDelete.isEmpty()) {
                    connection.keyCommands().del(keysToDelete.toArray(new byte[0][]));
                }
                return null;
            });
        } catch (Exception ignored) {
            // 防止偶发异常阻碍后续清理
        }
    }

    public static void cleanupIsolation(ApplicationContext springContext, IsolationMeta meta) {
        if (meta == null) {
            TestIsolationContext.clear();
            return;
        }

        try {
            DataSource dataSource = springContext.getBean(DataSource.class);
            dropSchema(dataSource, meta.schemaName());
        } catch (Exception ignored) {
        }

        try {
            StringRedisTemplate redisTemplate = springContext.getBean(StringRedisTemplate.class);
            cleanRedisNamespace(redisTemplate, meta.redisNamespace());
        } catch (Exception ignored) {
        } finally {
            TestIsolationContext.clear();
        }
    }
}
