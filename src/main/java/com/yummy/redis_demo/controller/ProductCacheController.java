package com.yummy.redis_demo.controller;

import com.yummy.redis_demo.cache.product.Product;
import com.yummy.redis_demo.cache.product.ProductQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.NoSuchElementException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** {@code @Cacheable} Cache-Aside 데모 API. 같은 id를 연속 호출해 응답 시간 차이를 비교한다. */
@Tag(name = "cache-aside-product")
@RestController
@RequestMapping("/cache/products")
public class ProductCacheController {

    private final ProductQueryService productQueryService;

    public ProductCacheController(ProductQueryService productQueryService) {
        this.productQueryService = productQueryService;
    }

    @Operation(
            summary = "상품 조회 (Cache-Aside)",
            description =
                    "첫 호출은 DB(가짜, ~300ms) 후 Redis에 적재(@Cacheable cacheNames=products#1m). Redis 키 예: products::1")
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Product> get(@PathVariable("id") long id) {
        try {
            return ResponseEntity.ok(productQueryService.getById(id));
        } catch (NoSuchElementException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    @Operation(summary = "상품 캐시 무효화", description = "다음 GET에서 다시 DB 조회 후 캐시 적재")
    @DeleteMapping(path = "/{id}")
    public ResponseEntity<Void> evict(@PathVariable("id") long id) {
        productQueryService.evictById(id);
        return ResponseEntity.noContent().build();
    }
}
