package com.yummy.redis_demo.cache.product;

import java.util.NoSuchElementException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * Cache-Aside 패턴 예시.
 *
 * <ol>
 *   <li>조회 요청 → 캐시(Redis)에 키가 있으면 즉시 반환(캐시 히트).
 *   <li>없으면(미스) → {@link ProductRepository} 로 DB 조회 후 결과를 캐시에 적재하고 반환.
 * </ol>
 *
 * <p>TTL 은 {@code cacheNames} 의 {@code #1m} 접미사로 지정한다({@link com.yummy.redis_demo.config.cache.TtlAwareRedisCacheManager}).
 */
@Service
public class ProductQueryService {

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Cacheable(cacheNames = "products#1m", key = "#id")
    public Product getById(long id) {
        return productRepository
                .findById(id)
                .orElseThrow(() -> new NoSuchElementException("product not found: " + id));
    }

    @CacheEvict(cacheNames = "products#1m", key = "#id")
    public void evictById(long id) {
        // 데모: DB 업데이트는 생략하고 캐시만 무효화
    }
}
