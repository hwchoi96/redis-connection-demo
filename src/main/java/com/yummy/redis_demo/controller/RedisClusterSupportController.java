package com.yummy.redis_demo.controller;

import com.yummy.redis_demo.service.RedisClusterService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Redis Cluster 문자열 값에 대한 최소 REST CRUD(등록·조회·삭제). {@link RedisStandaloneSupportController} 와 같은 계약이다.
 * 키 해시 슬롯에 따라 노드가 나뉜다는 점만 다르다.
 */
@Tag(name = "cluster-redis")
@RestController
@RequestMapping("/cluster/redis")
public class RedisClusterSupportController {

    private final RedisClusterService redisClusterService;

    public RedisClusterSupportController(RedisClusterService redisClusterService) {
        this.redisClusterService = redisClusterService;
    }

    /** 키가 없으면 404. */
    @GetMapping(path = "/{key}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RedisEntryResponse> get(@PathVariable("key") String key) {
        if (!StringUtils.hasText(key)) {
            return ResponseEntity.badRequest().build();
        }
        return redisClusterService
                .get(key)
                .map(value -> ResponseEntity.ok(new RedisEntryResponse(key, value)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** 값 저장. 선택적으로 TTL(초)을 줄 수 있다. 이미 있으면 덮어쓴다(upsert). */
    @PutMapping(path = "/{key}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> upsert(@PathVariable("key") String key, @RequestBody UpsertBody body) {
        if (!StringUtils.hasText(key) || body == null || !StringUtils.hasText(body.value())) {
            return ResponseEntity.badRequest().build();
        }
        if (body.ttlSeconds() != null && body.ttlSeconds() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (body.ttlSeconds() != null) {
            redisClusterService.set(key, body.value(), Duration.ofSeconds(body.ttlSeconds()));
        } else {
            redisClusterService.set(key, body.value());
        }
        return ResponseEntity.noContent().build();
    }

    /** 키가 있으면 지우고 204, 없으면 404. */
    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable("key") String key) {
        if (!StringUtils.hasText(key)) {
            return ResponseEntity.badRequest().build();
        }
        if (!redisClusterService.delete(key)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    public record RedisEntryResponse(String key, String value) {}

    public record UpsertBody(String value, Long ttlSeconds) {}
}
