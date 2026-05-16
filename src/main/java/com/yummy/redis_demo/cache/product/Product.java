package com.yummy.redis_demo.cache.product;

/**
 * Cache-Aside 데모용 도메인 모델. {@link com.yummy.redis_demo.cache.product.ProductQueryService} 가
 * {@code @Cacheable} 로 Redis에 직렬화한다.
 */
public record Product(long id, String name, long priceKrw) {}
