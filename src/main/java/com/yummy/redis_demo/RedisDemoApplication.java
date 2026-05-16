package com.yummy.redis_demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.yummy.redis_demo.config.redis.AppRedisProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppRedisProperties.class)
public class RedisDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedisDemoApplication.class, args);
    }

}
