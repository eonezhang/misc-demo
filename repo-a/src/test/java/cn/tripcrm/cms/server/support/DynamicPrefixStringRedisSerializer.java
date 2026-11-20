package cn.tripcrm.cms.server.support;

import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.data.redis.serializer.StringRedisSerializer;

public class DynamicPrefixStringRedisSerializer implements RedisSerializer<String> {

    private final StringRedisSerializer delegate = StringRedisSerializer.UTF_8;

    @Override
    public byte[] serialize(String string) throws SerializationException {
        if (string == null) {
            return null;
        }
        String namespace = TestIsolationContext.getRedisNamespace();
        String finalKey = (namespace != null && !namespace.isBlank()) 
                ? namespace + ":" + string 
                : string;
        return delegate.serialize(finalKey);
    }

    @Override
    public String deserialize(byte[] bytes) throws SerializationException {
        String rawKey = delegate.deserialize(bytes);
        if (rawKey == null) {
            return null;
        }
        String namespace = TestIsolationContext.getRedisNamespace();
        if (namespace != null && rawKey.startsWith(namespace + ":")) {
            return rawKey.substring(namespace.length() + 1);
        }
        return rawKey;
    }
}