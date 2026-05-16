package com.yummy.redis_demo.config.redis.standalone;

import com.yummy.redis_demo.config.redis.AppRedisProperties;
import com.yummy.redis_demo.config.redis.RedisTemplateFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.util.StringUtils;

/** Standalone 단일 노드 접속 및 RedisTemplate 제공. 다른 모듈이 팩토리 한 개만 주입받을 때 우선된다. */
@Configuration(proxyBeanMethods = false)
public class RedisStandaloneConfig {

    /**
     * 타입만 맞는 단일 {@link RedisConnectionFactory} 빈이 필요할 때 선택되도록 Primary 로 둔다.
     * 직렬화 레이어나 풀은 Spring Data Lettuce 기본.
     */
    @Bean(name = "redisStandaloneConnectionFactory")
    @Primary
    public RedisConnectionFactory redisStandaloneConnectionFactory(AppRedisProperties properties) {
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

        RedisStandaloneConfiguration configuration = new RedisStandaloneConfiguration();
        configuration.setHostName(cfg.getHost());
        configuration.setPort(cfg.getPort());
        configuration.setDatabase(cfg.getDatabase());

        if (StringUtils.hasText(cfg.getUsername())) {
            configuration.setUsername(cfg.getUsername());
        }
        if (StringUtils.hasText(cfg.getPassword())) {
            configuration.setPassword(RedisPassword.of(cfg.getPassword()));
        }

        return new LettuceConnectionFactory(configuration);
    }

    /** Standalone 팩토리에 묶인 키/값 문자열 템플릿. */
    @Bean(name = "redisStandaloneTemplate")
    public RedisTemplate<String, String> redisStandaloneTemplate(
            @Qualifier("redisStandaloneConnectionFactory") RedisConnectionFactory connectionFactory) {
        return RedisTemplateFactory.stringTemplate(connectionFactory);
    }
}
