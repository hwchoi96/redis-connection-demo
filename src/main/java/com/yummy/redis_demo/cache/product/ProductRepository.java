package com.yummy.redis_demo.cache.product;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Repository;

/**
 * 느린 DB를 흉내 낸다. {@link ProductQueryService} 가 캐시에 없을 때만 이 레이어가 호출된다(Cache-Aside).
 */
@Repository
public class ProductRepository {

    private static final Map<Long, Product> STORE = Map.of(
            1L, new Product(1L, "Mechanical Keyboard", 89_000L),
            2L, new Product(2L, "27-inch Monitor", 349_000L),
            3L, new Product(3L, "USB-C Hub", 45_000L));

    /** 의도적으로 지연을 넣어 캐시 히트/미스 차이를 체감할 수 있게 한다. */
    public Optional<Product> findById(long id) {
        try {
            TimeUnit.MILLISECONDS.sleep(300);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while loading product " + id, ex);
        }
        return Optional.ofNullable(STORE.get(id));
    }
}
