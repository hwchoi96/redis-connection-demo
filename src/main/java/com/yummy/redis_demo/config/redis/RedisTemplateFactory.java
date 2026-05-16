package com.yummy.redis_demo.config.redis;

import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

public final class RedisTemplateFactory {

    private RedisTemplateFactory() {}

    public static RedisTemplate<String, String> stringTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        StringRedisSerializer string = new StringRedisSerializer();
        template.setKeySerializer(string);
        template.setHashKeySerializer(string);
        template.setValueSerializer(string);
        template.setHashValueSerializer(string);
        template.afterPropertiesSet();
        return template;
    }
}
