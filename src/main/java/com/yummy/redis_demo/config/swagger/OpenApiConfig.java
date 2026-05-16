package com.yummy.redis_demo.config.swagger;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** springdoc Swagger UI 에 노출되는 OpenAPI 메타데이터 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    public OpenAPI redisDemoApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("redis_demo")
                                .description("Standalone·Cluster Redis CRUD 테스트용 REST API")
                                .version("0.0.1"))
                .tags(List.of(
                        new Tag().name("standalone-redis").description("단일 노드 Redis (Lettuce)"),
                        new Tag().name("cluster-redis").description("Redis Cluster (Lettuce)")));
    }
}
