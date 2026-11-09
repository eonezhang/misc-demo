package cn.tripcrm.cms.server.support;

public final class TestIsolationContext {

    private static final ThreadLocal<String> CURRENT_SCHEMA = new InheritableThreadLocal<>();
    private static final ThreadLocal<String> REDIS_NAMESPACE = new InheritableThreadLocal<>();

    private TestIsolationContext() {}

    public static void setSchema(String schema) {
        CURRENT_SCHEMA.set(schema);
    }

    public static String getSchema() {
        return CURRENT_SCHEMA.get();
    }

    public static void setRedisNamespace(String namespace) {
        REDIS_NAMESPACE.set(namespace);
    }

    public static String getRedisNamespace() {
        return REDIS_NAMESPACE.get();
    }

    public static void clear() {
        CURRENT_SCHEMA.remove();
        REDIS_NAMESPACE.remove();
    }
}
