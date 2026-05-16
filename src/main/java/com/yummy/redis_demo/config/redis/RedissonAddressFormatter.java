package com.yummy.redis_demo.config.redis;

import org.springframework.util.StringUtils;

/** Redisson {@code redis://} / {@code rediss://} 접속 문자열 정규화. */
public final class RedissonAddressFormatter {

    private RedissonAddressFormatter() {}

    /** {@code standalone.host} 과 {@code port} 로 단일 노드 접속 문자열 생성. 호스트가 {@code [::1]} 처럼 대괄호를 쓰면 그대로 유지된다. */
    public static String redisUrl(String host, int port) {
        if (!StringUtils.hasText(host)) {
            throw new IllegalArgumentException("Redis host must not be blank");
        }
        return "redis://" + host.trim() + ":" + port;
    }

    /**
     * {@code host:port}, {@code [IPv6-host]:port} 또는 이미 {@code redis(s)://…} 접두가 붙은 값을 반환한다. Cluster 노드 항목에 그대로 쓸 수 있다.
     */
    public static String redisUrl(String endpoint) {
        if (!StringUtils.hasText(endpoint)) {
            throw new IllegalArgumentException("Redis endpoint must not be blank");
        }
        String trimmed = endpoint.trim();
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("redis://") || lower.startsWith("rediss://")) {
            return trimmed;
        }
        return "redis://" + trimmed;
    }
}
