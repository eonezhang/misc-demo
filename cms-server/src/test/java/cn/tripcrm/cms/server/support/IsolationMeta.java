package cn.tripcrm.cms.server.support;

/**
 * 封装测试隔离所需的 Schema 和 Redis 命名空间。
 */
public record IsolationMeta(String schemaName, String redisNamespace) {}
