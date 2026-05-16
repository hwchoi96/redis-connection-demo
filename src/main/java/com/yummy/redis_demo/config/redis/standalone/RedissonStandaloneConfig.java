package com.yummy.redis_demo.config.redis.standalone;

import com.yummy.redis_demo.config.redis.AppRedisProperties;
import com.yummy.redis_demo.config.redis.RedissonAddressFormatter;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.redisson.config.SingleServerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Standalone 전용 {@link RedissonClient}. Lettuce 의 {@link org.springframework.data.redis.connection.RedisConnectionFactory} 과는
 * 독립 연결풀을 사용한다({@link AppRedisProperties} 동일 속성 참조). {@code lazyInitialization} 은 첫 API 호출까지 TCP 연결 시도를 미루며,
 * Redis 미기동 상태의 컨텍스트 로딩(예: 단위 테스트)을 통과하게 한다.
 */
@Configuration(proxyBeanMethods = false)
public class RedissonStandaloneConfig {

    @Bean(name = "redissonStandaloneClient", destroyMethod = "shutdown")
    public RedissonClient redissonStandaloneClient(AppRedisProperties properties) {
        AppRedisProperties.Standalone cfg = properties.getStandalone();
        if (!StringUtils.hasText(cfg.getHost())) {
            throw new IllegalStateException("app.redis.standalone.host must be set in application YAML");
        }
        if (cfg.getPort() == null) {
            throw new IllegalStateException("app.redis.standalone.port must be set in application YAML");
        }
        if (cfg.getDatabase() == null) {
            throw new IllegalStateException("app.redis.standalone.database must be set in application YAML");
        }

        Config config = new Config();
        config.setLazyInitialization(true);

        SingleServerConfig server =
                config.useSingleServer().setAddress(RedissonAddressFormatter.redisUrl(cfg.getHost(), cfg.getPort()));
        server.setDatabase(cfg.getDatabase());
        if (StringUtils.hasText(cfg.getUsername())) {
            server.setUsername(cfg.getUsername());
        }
        if (StringUtils.hasText(cfg.getPassword())) {
            server.setPassword(cfg.getPassword());
        }

        return Redisson.create(config);
    }
}
