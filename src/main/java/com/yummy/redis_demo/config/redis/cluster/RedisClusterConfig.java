package com.yummy.redis_demo.config.redis.cluster;

import com.yummy.redis_demo.config.redis.AppRedisProperties;
import com.yummy.redis_demo.config.redis.RedisTemplateFactory;
import io.lettuce.core.ReadFrom;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.cluster.ClusterClientOptions;
import io.lettuce.core.cluster.ClusterTopologyRefreshOptions;
import io.lettuce.core.resource.DefaultClientResources;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/** Redis Cluster용 연결·템플릿과 Lettuce 세부 설정을 조합한다. */
@Configuration(proxyBeanMethods = false)
public class RedisClusterConfig {

    @Bean(name = "redisClusterConnectionFactory")
    public RedisConnectionFactory redisClusterConnectionFactory(AppRedisProperties properties) {
        AppRedisProperties.Cluster cfg = properties.getCluster();
        if (CollectionUtils.isEmpty(cfg.getNodes())) {
            throw new IllegalStateException("app.redis.cluster.nodes must not be empty");
        }

        RedisClusterConfiguration configuration = new RedisClusterConfiguration(cfg.getNodes());
        if (cfg.getMaxRedirects() != null) {
            configuration.setMaxRedirects(cfg.getMaxRedirects());
        }
        if (StringUtils.hasText(cfg.getUsername())) {
            configuration.setUsername(cfg.getUsername());
        }
        if (StringUtils.hasText(cfg.getPassword())) {
            configuration.setPassword(RedisPassword.of(cfg.getPassword()));
        }

        if (!needsLettuceClientConfiguration(cfg)) {
            return new LettuceConnectionFactory(configuration);
        }

        LettuceClientConfiguration clientConfiguration =
                lettuceClientConfiguration(cfg.getLettuce(), cfg.getClientConnectHost());
        return new LettuceConnectionFactory(configuration, clientConfiguration);
    }

    @Bean(name = "redisClusterTemplate")
    public RedisTemplate<String, String> redisClusterTemplate(
            @Qualifier("redisClusterConnectionFactory") RedisConnectionFactory connectionFactory) {
        return RedisTemplateFactory.stringTemplate(connectionFactory);
    }

    private static boolean needsLettuceClientConfiguration(AppRedisProperties.Cluster cfg) {
        return StringUtils.hasText(cfg.getClientConnectHost()) || usesCustomLettuce(cfg.getLettuce());
    }

    /**
     * {@link LettuceClientConfiguration} 또는 {@link ClusterClientOptions}가 필요할지 여부.
     * 토폴로지 속성만 채워 두고 {@code topology-refresh.enabled=false} 로 둔 경우에도 검증 에러 분기까지 도달해야 하므로
     * 여기선 true 로 본다.
     */
    private static boolean usesCustomLettuce(AppRedisProperties.Lettuce lettuce) {
        AppRedisProperties.TopologyRefresh topology = lettuce.getTopologyRefresh();

        boolean hasDetailedTopologyWithoutSwitch =
                !topology.isEnabled()
                        && hasTopologyRefreshDetails(
                                topology); // 세부 속성만 있고 스위치를 깜박했을 때 시작 단계에서 잡기 위함

        if (hasDetailedTopologyWithoutSwitch) {
            return true;
        }

        if (StringUtils.hasText(lettuce.getReadFrom())) {
            return true;
        }
        if (lettuce.getCommandTimeout() != null
                || lettuce.getConnectTimeout() != null
                || lettuce.getShutdownTimeout() != null
                || lettuce.getShutdownQuietPeriod() != null) {
            return true;
        }
        if (lettuce.getValidateClusterNodeMembership() != null) {
            return true;
        }

        return topology.isEnabled()
                || hasTopologyRefreshDetails(topology);
    }

    /** 사용자가 Lettuce 빌더에 넘긴 토폴로지 관련 속성 중 하나라도 있는지 검사한다. */
    private static boolean hasTopologyRefreshDetails(AppRedisProperties.TopologyRefresh tr) {
        return tr.getPeriod() != null
                || tr.getAdaptive() != null
                || tr.getDynamicRefreshSources() != null
                || tr.getAdaptiveTriggersTimeout() != null
                || tr.getRefreshTriggersReconnectAttempts() != null
                || tr.getCloseStaleConnections() != null;
    }

    /** 속성 순서와 무관하게 빌더에 안전하게 반영되도록 한 곳으로 모았다. */
    private static LettuceClientConfiguration lettuceClientConfiguration(
            AppRedisProperties.Lettuce lettuce, String clientConnectHost) {
        LettuceClientConfiguration.LettuceClientConfigurationBuilder builder =
                LettuceClientConfiguration.builder();

        if (StringUtils.hasText(clientConnectHost)) {
            builder.clientResources(DefaultClientResources.builder()
                    .socketAddressResolver(ClusterClientSocketAddressResolver.create(clientConnectHost))
                    .build());
        }

        ReadFrom readFrom = parseReadFrom(lettuce.getReadFrom());
        if (readFrom != null) {
            builder.readFrom(readFrom);
        }

        if (lettuce.getCommandTimeout() != null) {
            builder.commandTimeout(lettuce.getCommandTimeout());
        }

        if (lettuce.getShutdownTimeout() != null) {
            builder.shutdownTimeout(lettuce.getShutdownTimeout());
        }

        if (lettuce.getShutdownQuietPeriod() != null) {
            builder.shutdownQuietPeriod(lettuce.getShutdownQuietPeriod());
        }

        AppRedisProperties.TopologyRefresh topology = lettuce.getTopologyRefresh();
        boolean hasDetailedTopologyWithoutSwitch =
                !topology.isEnabled() && hasTopologyRefreshDetails(topology);

        if (hasDetailedTopologyWithoutSwitch) {
            throw new IllegalStateException(
                    "app.redis.cluster.lettuce.topology-refresh.enabled must be true when other topology refresh fields are set");
        }

        /*
         * validateClusterNodeMembership / topology 활성 여부가 있거나 connectTimeout 이 있어도
         * 클러스터 모드에선 ClusterClientOptions 로 묶어서 반영한다.
         */
        boolean needClusterClientOptions = lettuce.getValidateClusterNodeMembership() != null
                || topology.isEnabled()
                || lettuce.getConnectTimeout() != null;

        if (needClusterClientOptions) {
            ClusterClientOptions.Builder options = ClusterClientOptions.builder();
            if (lettuce.getConnectTimeout() != null) {
                options.socketOptions(SocketOptions.builder()
                        .connectTimeout(lettuce.getConnectTimeout())
                        .build());
            }
            if (lettuce.getValidateClusterNodeMembership() != null) {
                options.validateClusterNodeMembership(lettuce.getValidateClusterNodeMembership());
            }
            if (topology.isEnabled()) {
                options.topologyRefreshOptions(buildTopologyRefresh(topology));
            }
            builder.clientOptions(options.build());
        }

        return builder.build();
    }

    /** YAML 필드를 Lettuce 빌더 호출 순서 그대로 옮김(enabled=false 라면 빈 객체에 가깝게 남음). */
    private static ClusterTopologyRefreshOptions buildTopologyRefresh(AppRedisProperties.TopologyRefresh tr) {
        ClusterTopologyRefreshOptions.Builder topology = ClusterTopologyRefreshOptions.builder();

        if (tr.getPeriod() != null) {
            topology.enablePeriodicRefresh(tr.getPeriod());
        }
        if (Boolean.TRUE.equals(tr.getAdaptive())) {
            topology.enableAllAdaptiveRefreshTriggers();
        }
        if (tr.getDynamicRefreshSources() != null) {
            topology.dynamicRefreshSources(tr.getDynamicRefreshSources());
        }
        if (tr.getAdaptiveTriggersTimeout() != null) {
            topology.adaptiveRefreshTriggersTimeout(tr.getAdaptiveTriggersTimeout());
        }
        if (tr.getRefreshTriggersReconnectAttempts() != null) {
            topology.refreshTriggersReconnectAttempts(tr.getRefreshTriggersReconnectAttempts());
        }
        if (tr.getCloseStaleConnections() != null) {
            topology.closeStaleConnections(tr.getCloseStaleConnections());
        }

        return topology.build();
    }

    /** 설정 문자열을 Lettuce enum 으로 변환하고, 허용되지 않는 값이면 설명 문자열과 함께 실패시킨다. */
    private static ReadFrom parseReadFrom(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }

        try {
            return ReadFrom.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "Invalid Lettuce ReadFrom [%s]; use constants such as MASTER, REPLICA_PREFERRED, NEAREST"
                            .formatted(raw.trim()),
                    ex);
        }
    }
}
