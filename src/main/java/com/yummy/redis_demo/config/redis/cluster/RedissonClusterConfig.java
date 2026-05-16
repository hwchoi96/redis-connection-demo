package com.yummy.redis_demo.config.redis.cluster;

import com.yummy.redis_demo.config.redis.AppRedisProperties;
import com.yummy.redis_demo.config.redis.RedissonAddressFormatter;
import java.time.Duration;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.ClusterServersConfig;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/** Cluster 전용 {@link RedissonClient}. 부트스트랩 노드는 {@link AppRedisProperties.Cluster#getNodes()} 과 동일. 레이지 초기화로 컨텍스트 기동 단계에서는 연결하지 않는다. */
@Configuration(proxyBeanMethods = false)
public class RedissonClusterConfig {

    @Bean(name = "redissonClusterClient", destroyMethod = "shutdown")
    public RedissonClient redissonClusterClient(AppRedisProperties properties) {
        AppRedisProperties.Cluster cfg = properties.getCluster();
        if (CollectionUtils.isEmpty(cfg.getNodes())) {
            throw new IllegalStateException("app.redis.cluster.nodes must not be empty");
        }

        Config config = new Config();
        config.setLazyInitialization(true); // tcp connection 이후에 redisson 이 동작하도록 lazy init

        ClusterServersConfig clusterServers = config.useClusterServers();

        String[] urls = cfg.getNodes().stream().map(RedissonAddressFormatter::redisUrl).toArray(String[]::new);
        clusterServers.addNodeAddress(urls);

        if (StringUtils.hasText(cfg.getUsername())) {
            clusterServers.setUsername(cfg.getUsername());
        }
        if (StringUtils.hasText(cfg.getPassword())) {
            clusterServers.setPassword(cfg.getPassword());
        }

        AppRedisProperties.Lettuce lettuce = cfg.getLettuce();
        Duration connect = lettuce.getConnectTimeout();
        if (connect != null) {
            long ms = connect.toMillis();
            clusterServers.setConnectTimeout(ms > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ms);
        }
        Duration command = lettuce.getCommandTimeout();
        if (command != null) {
            long ms = command.toMillis();
            clusterServers.setTimeout(ms > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ms);
        }

        return Redisson.create(config);
    }
}
