package cn.tripcrm.cms.server.support;

import com.redis.testcontainers.RedisContainer;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.testcontainers.utility.DockerImageName;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer ;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;

import javax.sql.DataSource;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:17-alpine");
    private static final DockerImageName REDIS_IMAGE = DockerImageName.parse("redis:7.4-alpine");

    /**
     * PostgreSQL 生产级配置：
     * 1. 锁定具体镜像标签（禁止使用 :latest 导致 CI 行为漂移）
     * 2. 挂载 /dev/shm 临时目录减少磁盘 I/O，提高集成测试速度
     */
    @Bean
    @ServiceConnection
    public PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE)
                .withDatabaseName("testdb")
                .withUsername("testuser")
                .withPassword("testpass")
                .withSharedMemorySize(512L * 1024 * 1024) // 512MB shm
                .waitingFor(Wait.defaultWaitStrategy().withStartupTimeout(Duration.ofSeconds(60)))
                .withReuse(true); // 本地调试支持复用
    }

    /**
     * Redis 容器配置：
     * @ServiceConnection 会自动注入 spring.data.redis.host 与 port
     */
    @Bean
    @ServiceConnection(name = "redis")
    public RedisContainer redisContainer() {
        return new RedisContainer(REDIS_IMAGE)
                .waitingFor(Wait.forLogMessage(".*Ready to accept connections.*\\n", 1))
                .withReuse(true);
    }

    /** 必须早于 Spring Security 与 Session 过滤器执行，否则鉴权查库时仍是默认 schema。 */
    @Bean
    public FilterRegistrationBean<TestIsolationHeaderFilter> testIsolationHeaderFilter() {
        FilterRegistrationBean<TestIsolationHeaderFilter> registration =
                new FilterRegistrationBean<>(new TestIsolationHeaderFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * 包装数据源为动态 Schema 路由数据源
     */
    @Bean
    public static BeanPostProcessor dataSourceRoutingPostProcessor() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                if (bean instanceof DataSource ds && !(bean instanceof DynamicSchemaRoutingDataSource)) {
                    return new DynamicSchemaRoutingDataSource(ds);
                }
                return bean;
            }
        };
    }

    /**
     * 配置使用动态前缀的 StringRedisTemplate
     */
    @Bean
    @Primary
    public StringRedisTemplate testStringRedisTemplate(RedisConnectionFactory factory) {
        StringRedisTemplate template = new StringRedisTemplate(factory);
        DynamicPrefixStringRedisSerializer serializer = new DynamicPrefixStringRedisSerializer();
        template.setKeySerializer(serializer);
        template.setHashKeySerializer(serializer);
        template.afterPropertiesSet();
        return template;
    }
}