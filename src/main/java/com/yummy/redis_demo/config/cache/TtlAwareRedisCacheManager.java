package com.yummy.redis_demo.config.cache;

import java.time.Duration;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.util.StringUtils;

/**
 * {@code @Cacheable(cacheNames = "products#1m")} 처럼 캐시 이름 뒤 {@code #} 접미사로 TTL 을 지정한다.
 * Redis 키 접두사는 {@code #} 앞 이름만 사용한다(예: {@code products::1}).
 */
public class TtlAwareRedisCacheManager extends RedisCacheManager {

    public TtlAwareRedisCacheManager(RedisCacheWriter cacheWriter, RedisCacheConfiguration defaultCacheConfiguration) {
        super(cacheWriter, defaultCacheConfiguration);
    }

    @Override
    protected RedisCache createRedisCache(String name, RedisCacheConfiguration cacheConfig) {
        ParsedCacheName parsed = ParsedCacheName.parse(name);
        if (parsed.ttl != null) {
            cacheConfig = cacheConfig.entryTtl(parsed.ttl);
        }
        return super.createRedisCache(parsed.cacheName, cacheConfig);
    }

    private record ParsedCacheName(String cacheName, Duration ttl) {

        static ParsedCacheName parse(String raw) {
            int hash = raw.lastIndexOf('#');
            if (hash <= 0 || hash == raw.length() - 1) {
                return new ParsedCacheName(raw, null);
            }
            String cacheName = raw.substring(0, hash);
            String ttlSuffix = raw.substring(hash + 1).trim();
            if (!StringUtils.hasText(ttlSuffix)) {
                return new ParsedCacheName(cacheName, null);
            }
            return new ParsedCacheName(cacheName, parseTtl(ttlSuffix));
        }

        private static Duration parseTtl(String suffix) {
            if (suffix.endsWith("ms")) {
                return Duration.ofMillis(Long.parseLong(suffix.substring(0, suffix.length() - 2)));
            }
            if (suffix.endsWith("s")) {
                return Duration.ofSeconds(Long.parseLong(suffix.substring(0, suffix.length() - 1)));
            }
            if (suffix.endsWith("m")) {
                return Duration.ofMinutes(Long.parseLong(suffix.substring(0, suffix.length() - 1)));
            }
            if (suffix.endsWith("h")) {
                return Duration.ofHours(Long.parseLong(suffix.substring(0, suffix.length() - 1)));
            }
            if (suffix.endsWith("d")) {
                return Duration.ofDays(Long.parseLong(suffix.substring(0, suffix.length() - 1)));
            }
            return Duration.ofSeconds(Long.parseLong(suffix));
        }
    }
}
