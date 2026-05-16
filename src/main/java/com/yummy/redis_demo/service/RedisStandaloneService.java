package com.yummy.redis_demo.service;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

/**
 * Standalone 전용 Redis: {@link RedisTemplate} 으로 문자열 연산, {@link RedissonClient} 로 분산 락.
 * 논리 DB 는 {@code application.yaml} 의 {@code app.redis.standalone.database} 하나만 사용한다.
 */
@Service
public class RedisStandaloneService {

    private final RedisTemplate<String, String> redisTemplate;
    private final RedissonClient redissonStandalone;

    public RedisStandaloneService(
            @Qualifier("redisStandaloneTemplate") RedisTemplate<String, String> redisTemplate,
            @Qualifier("redissonStandaloneClient") RedissonClient redissonStandalone) {
        this.redisTemplate = redisTemplate;
        this.redissonStandalone = redissonStandalone;
    }

    /** 키에 값을 덮어쓴다. TTL 없음. */
    public void set(String key, String value) {
        Assert.hasText(key, "key must not be blank");
        Assert.notNull(value, "value must not be null");
        redisTemplate.opsForValue().set(key, value);
    }

    /** 지정 TTL 후 만료되도록 값을 저장한다. */
    public void set(String key, String value, Duration ttl) {
        Assert.hasText(key, "key must not be blank");
        Assert.notNull(value, "value must not be null");
        Assert.notNull(ttl, "ttl must not be null");
        Assert.isTrue(!ttl.isNegative() && !ttl.isZero(), "ttl must be positive");
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    /** 키에 대한 값을 Optional 로 반환한다. 없으면 empty. */
    public Optional<String> get(String key) {
        Assert.hasText(key, "key must not be blank");
        return Optional.ofNullable(redisTemplate.opsForValue().get(key));
    }

    /** 키가 있으면 제거하고 true, 없으면 false. */
    public boolean delete(String key) {
        Assert.hasText(key, "key must not be blank");
        return Boolean.TRUE.equals(redisTemplate.delete(key));
    }

    /** 키 존재 여부. */
    public boolean hasKey(String key) {
        Assert.hasText(key, "key must not be blank");
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * Standalone Redisson 으로 이름이 {@code lockKey} 인 분산 락 객체를 가져온다.
     * 락 획득·해제는 호출 측에서 {@link RLock#lock()} / {@link RLock#unlock()} 등으로 처리한다(반드시 {@code finally} 에서 unlock).
     */
    public RLock getDistributedLock(String lockKey) {
        Assert.hasText(lockKey, "lockKey must not be blank");
        return redissonStandalone.getLock(lockKey);
    }

    /**
     * 최대 {@code wait} 동안 락 획득을 시도한다. true 면 현재 스레드가 보유하므로 처리 후 {@link #unlockIfHeld(String)} 로 풀어야 한다.
     * 인터럽트 시 스레드 인터럽트 상태를 복구하고 false 를 반환한다.
     */
    public boolean tryAcquireLock(String lockKey, Duration wait) {
        Assert.hasText(lockKey, "lockKey must not be blank");
        Assert.notNull(wait, "wait must not be null");
        RLock lock = getDistributedLock(lockKey);
        try {
            return lock.tryLock(wait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * {@code lockKey} 에 해당하는 락을 현재 스레드가 잡고 있을 때만 {@code unlock}. 획득 실패 경로에서는 호출해도 무방하다.
     */
    public void unlockIfHeld(String lockKey) {
        Assert.hasText(lockKey, "lockKey must not be blank");
        unlockIfHeldByCurrentThread(getDistributedLock(lockKey));
    }

    /**
     * 락을 획득한 뒤 {@code action} 을 실행하고 해제한다. 블로킹 획득(대기 제한 없음); Redisson watchdog 이 임대를 연장할 수 있다.
     */
    public void runWithLock(String lockKey, Runnable action) {
        Assert.hasText(lockKey, "lockKey must not be blank");
        Assert.notNull(action, "action must not be null");
        RLock lock = getDistributedLock(lockKey);
        lock.lock();
        try {
            action.run();
        } finally {
            unlockIfHeldByCurrentThread(lock);
        }
    }

    /**
     * 락을 {@code lease} 동안만 유지하고 자동 만료된다(장애 시 데드락 완화). 획득·실행·해제 흐름은 {@link #runWithLock} 과 같다.
     */
    public void runWithLockLease(String lockKey, Duration lease, Runnable action) {
        Assert.hasText(lockKey, "lockKey must not be blank");
        Assert.notNull(lease, "lease must not be null");
        Assert.isTrue(!lease.isNegative() && !lease.isZero(), "lease must be positive");
        Assert.notNull(action, "action must not be null");

        RLock lock = getDistributedLock(lockKey);
        lock.lock(lease.toMillis(), TimeUnit.MILLISECONDS);
        try {
            action.run();
        } finally {
            unlockIfHeldByCurrentThread(lock);
        }
    }

    private static void unlockIfHeldByCurrentThread(RLock lock) {
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }
}
