package com.yummy.redis_demo.controller;

import com.yummy.redis_demo.service.RedisStandaloneService;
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
 * Standalone Redis 문자열 값에 대한 최소 REST CRUD(등록·조회·삭제).
 * 키는 URL 세그먼트 한 줄에 맞도록 단순 키를 가정한다(복잡한 키는 클라이언트에서 적절히 인코딩).
 */
@Tag(name = "standalone-redis")
@RestController
@RequestMapping("/standalone/redis")
public class RedisStandaloneSupportController {

    private final RedisStandaloneService redisStandaloneService;

    public RedisStandaloneSupportController(RedisStandaloneService redisStandaloneService) {
        this.redisStandaloneService = redisStandaloneService;
    }

    /** 키가 없으면 404. */
    @GetMapping(path = "/{key}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RedisEntryResponse> get(@PathVariable("key") String key) {
        if (!StringUtils.hasText(key)) {
            return ResponseEntity.badRequest().build();
        }
        return redisStandaloneService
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
            redisStandaloneService.set(key, body.value(), Duration.ofSeconds(body.ttlSeconds()));
        } else {
            redisStandaloneService.set(key, body.value());
        }
        return ResponseEntity.noContent().build();
    }

    /** 키가 있으면 지우고 204, 없으면 404. */
    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable("key") String key) {
        if (!StringUtils.hasText(key)) {
            return ResponseEntity.badRequest().build();
        }
        if (!redisStandaloneService.delete(key)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    public record RedisEntryResponse(String key, String value) {}

    public record UpsertBody(String value, Long ttlSeconds) {}
}
