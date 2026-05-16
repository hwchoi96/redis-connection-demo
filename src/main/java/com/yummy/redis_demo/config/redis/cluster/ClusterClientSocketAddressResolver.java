package com.yummy.redis_demo.config.redis.cluster;

import io.lettuce.core.RedisURI;
import io.lettuce.core.resource.SocketAddressResolver;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import org.springframework.util.StringUtils;

/**
 * Docker Desktop 등에서 CLUSTER SLOTS 가 게이트웨이 IP(예: 192.168.65.254)를 주면, 호스트 JVM 은
 * 해당 주소로는 붙지 못한다. {@code clientConnectHost}(예: localhost) 로 호스트만 치환하고 포트는 유지한다.
 */
final class ClusterClientSocketAddressResolver extends SocketAddressResolver {

    private final String clientConnectHost;

    private ClusterClientSocketAddressResolver(String clientConnectHost) {
        this.clientConnectHost = clientConnectHost;
    }

    static SocketAddressResolver create(String clientConnectHost) {
        if (!StringUtils.hasText(clientConnectHost)) {
            return null;
        }
        return new ClusterClientSocketAddressResolver(clientConnectHost.trim());
    }

    @Override
    public SocketAddress resolve(RedisURI redisURI) {
        String discoveredHost = redisURI.getHost();
        if (shouldRemap(discoveredHost)) {
            return InetSocketAddress.createUnresolved(clientConnectHost, redisURI.getPort());
        }
        return super.resolve(redisURI);
    }

    private boolean shouldRemap(String discoveredHost) {
        if (!StringUtils.hasText(discoveredHost)) {
            return false;
        }
        if (clientConnectHost.equalsIgnoreCase(discoveredHost)) {
            return false;
        }
        return !"127.0.0.1".equals(discoveredHost) && !"localhost".equalsIgnoreCase(discoveredHost);
    }
}
