package com.yummy.redis_demo.config.redis;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 애플리케이션 전용 Redis 설정({@code app.redis.*}). Standalone과 Cluster를 동시에 사용하며,
 * {@code RedisConnectionFactory} 를 한 개만 주입받는 자동 구성은 {@code @Primary} 인 Standalone 팩토리를 쓴다.
 */
@ConfigurationProperties(prefix = "app.redis")
public class AppRedisProperties {

    private final Standalone standalone = new Standalone();
    private final Cluster cluster = new Cluster();

    public Standalone getStandalone() {
        return standalone;
    }

    public Cluster getCluster() {
        return cluster;
    }

    /** 단일 인스턴스 Redis(Standalone) 접속 정보. host/port/database 필수값은 코드에 두지 않고 {@code application.yaml} 에만 둔다. */
    public static class Standalone {

        /** Redis 호스트 또는 IP(YAML 에서 설정). */
        private String host;

        /** Redis TCP 포트(호스트 기준, YAML 필수). */
        private Integer port;

        /** 논리 DB 인덱스(Standalone 전용; YAML 에서 명시—Redis 기본값 0이라도 설정 파일에 적는 것을 권장). */
        private Integer database;

        /** ACL 사용자명 등. 비워 두면 미설정. */
        private String username;

        /** 인증 문자열. 비워 두면 미설정. */
        private String password;

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public Integer getPort() {
            return port;
        }

        public void setPort(Integer port) {
            this.port = port;
        }

        public Integer getDatabase() {
            return database;
        }

        public void setDatabase(Integer database) {
            this.database = database;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    /** Redis Cluster 접속 정보와 Lettuce 세부 설정. */
    public static class Cluster {

        /** 부트스트랩 노드 목록(host:port). 하나만 두어도 클라이언트가 CLUSTER SLOTS로 나머지를 학습한다. */
        private List<String> nodes = new ArrayList<>();

        /** 클러스터 전체 노드 공통 사용자명(AC). */
        private String username;

        /** 클러스터 전체 노드 공통 비밀번호. */
        private String password;

        /**
         * MOVED/ASK 리디렉션 최대 허용 횟수(클러스터 모드). 슬롯 맵과 실제가 어긋날 때의 안전 장치이다.
         * 미설정이면 기본값(보통 Lettuce 기본 동작을 따름).
         */
        private Integer maxRedirects;

        /**
         * 토폴로지·MOVED 로 받은 노드 호스트를 이 값으로 바꿔 접속한다. Docker 가 announce 한 게이트웨이 IP(192.168.65.x)를
         * 호스트 JVM 이 못 붙을 때 {@code localhost} 등으로 지정한다. 포트(700x)는 그대로 둔다.
         */
        private String clientConnectHost;

        /** 클러스터 전용 Lettuce 튜닝(토폴로지 리프레시 등). 생략 시 Spring Data 기본 팩토리만 사용한다. */
        private final Lettuce lettuce = new Lettuce();

        public List<String> getNodes() {
            return nodes;
        }

        public void setNodes(List<String> nodes) {
            this.nodes = nodes;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public Integer getMaxRedirects() {
            return maxRedirects;
        }

        public void setMaxRedirects(Integer maxRedirects) {
            this.maxRedirects = maxRedirects;
        }

        public String getClientConnectHost() {
            return clientConnectHost;
        }

        public void setClientConnectHost(String clientConnectHost) {
            this.clientConnectHost = clientConnectHost;
        }

        public Lettuce getLettuce() {
            return lettuce;
        }
    }

    /**
     * Lettuce 클러스터 클라이언트 옵션. 값이 하나도 없으면 {@code LettuceConnectionFactory(configuration)} 단일 생성자만
     * 사용하고, 아래 항목이 있으면 {@code LettuceClientConfiguration}을 조합해 팩토리에 넘긴다.
     */
    public static class Lettuce {

        /**
         * 읽기 라우팅 정책. Lettuce {@link io.lettuce.core.ReadFrom} 상수명(대소문자 무시),
         * 예: {@code MASTER}(쓰기/읽기 마스터), {@code REPLICA_PREFERRED}(가능하면 복제본), {@code NEAREST}(지연 낮은 노드).
         */
        private String readFrom;

        /**
         * 명령 단위 기본 타임아웃. 네트워크 지연이 큰 환경에서 hang을 피하려고 둔다.
         * 미설정이면 Spring Data/Lettuce 기본.
         */
        private Duration commandTimeout;

        /**
         * TCP 연결 타임아웃(클러스터 모드에서 토폴로지·MOVED 로 여러 노드에 붙을 때 별도로 걸린다).
         * 미설정이면 Lettuce/Netty 기본.
         */
        private Duration connectTimeout;

        /**
         * 클라이언트 종료 시 연결·리소스를 기다릴 최대 시간. 컨테이너/배포 시 graceful shutdown 에 영향을 준다.
         */
        private Duration shutdownTimeout;

        /** 종료 직전 조용히 기다리는 시간(큐 처리 등). 종료 과정 세분화 튜닝용. */
        private Duration shutdownQuietPeriod;

        /**
         * CLUSTER NODES 결과와 연결 가능한 노드가 일치하지 않으면 장애로 볼지 여부. 운영 환경에서 잘못된 엔드포인트 노출을 빨리
         * 깨달을 때 유용하나, 로컬 테스트 토폴로지에서는 false가 필요할 수 있다.
         */
        private Boolean validateClusterNodeMembership;

        /** 노드 증설·페일오버 후에도 올바른 슬롯 맵을 유지하기 위한 토폴로지 리프레시 규칙. */
        private final TopologyRefresh topologyRefresh = new TopologyRefresh();

        public String getReadFrom() {
            return readFrom;
        }

        public void setReadFrom(String readFrom) {
            this.readFrom = readFrom;
        }

        public Duration getCommandTimeout() {
            return commandTimeout;
        }

        public void setCommandTimeout(Duration commandTimeout) {
            this.commandTimeout = commandTimeout;
        }

        public Duration getConnectTimeout() {
            return connectTimeout;
        }

        public void setConnectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
        }

        public Duration getShutdownTimeout() {
            return shutdownTimeout;
        }

        public void setShutdownTimeout(Duration shutdownTimeout) {
            this.shutdownTimeout = shutdownTimeout;
        }

        public Duration getShutdownQuietPeriod() {
            return shutdownQuietPeriod;
        }

        public void setShutdownQuietPeriod(Duration shutdownQuietPeriod) {
            this.shutdownQuietPeriod = shutdownQuietPeriod;
        }

        public Boolean getValidateClusterNodeMembership() {
            return validateClusterNodeMembership;
        }

        public void setValidateClusterNodeMembership(Boolean validateClusterNodeMembership) {
            this.validateClusterNodeMembership = validateClusterNodeMembership;
        }

        public TopologyRefresh getTopologyRefresh() {
            return topologyRefresh;
        }
    }

    /**
     * Lettuce cluster topology refresh(슬롯·노드 맵 재조회). Spring Boot {@code spring.data.redis.lettuce.cluster.refresh.*}
     * 와 개념이 같고, 나머지 필드는 Lettuce API의 세부 빌더에 대응한다.
     *
     * <p>{@code enabled=false} 인데 다른 필드를 채운 경우 시작 시 검증 에러가 나도록 해, 실수 방지했다.
     */
    public static class TopologyRefresh {

        /**
         * false이면 명시적인 {@link io.lettuce.core.cluster.ClusterTopologyRefreshOptions}을 붙이지 않는다.
         * 토폴로지 속성 중 하나라도 적용하려면 true 로 켠다.
         */
        private boolean enabled = false;

        /**
         * 고정 간격 주기 리프레시. 미설정이면 타이머 기반 재조회를 켜지 않으므로 adaptive만 쓸 수 있다.
         */
        private Duration period;

        /**
         * true이면 Lettuce 가 제공하는 adaptive 트리거를 모두 켠다(MOVED/재연결 등 이벤트 기반).
         * null 이면 이 옵션을 건드리지 않음(바닐라 기본값 유지 의도).
         */
        private Boolean adaptive;

        /**
         * true이면 시드 노드뿐 아니라 접속 과정에서 발견된 노드도 토폴로지 조회 소스로 쓴다. 복잡한 네트워크에서는 true가
         * 유리할 수 있다. null 이면 Lettuce 기본.
         */
        private Boolean dynamicRefreshSources;

        /**
         * adaptive 트리거가 동시에 여러 번 일어날 때 한 번에 묶어 처리하는 상한 시간(과도한 폭주 방지).
         */
        private Duration adaptiveTriggersTimeout;

        /**
         * 일부 트리거(재연결 등)에서 토폴로지를 다시 읽기 전까지 허용할 재시도 횟수. 네트워크 불안정 시 튜닝 포인트.
         */
        private Integer refreshTriggersReconnectAttempts;

        /**
         * 토폴로지가 바뀐 뒤에도 과거 노드로 붙어 있는 연결을 정리할지. true 일 때 장기 실행 시 메모리/연결 누수를 줄인다.
         */
        private Boolean closeStaleConnections;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Duration getPeriod() {
            return period;
        }

        public void setPeriod(Duration period) {
            this.period = period;
        }

        public Boolean getAdaptive() {
            return adaptive;
        }

        public void setAdaptive(Boolean adaptive) {
            this.adaptive = adaptive;
        }

        public Boolean getDynamicRefreshSources() {
            return dynamicRefreshSources;
        }

        public void setDynamicRefreshSources(Boolean dynamicRefreshSources) {
            this.dynamicRefreshSources = dynamicRefreshSources;
        }

        public Duration getAdaptiveTriggersTimeout() {
            return adaptiveTriggersTimeout;
        }

        public void setAdaptiveTriggersTimeout(Duration adaptiveTriggersTimeout) {
            this.adaptiveTriggersTimeout = adaptiveTriggersTimeout;
        }

        public Integer getRefreshTriggersReconnectAttempts() {
            return refreshTriggersReconnectAttempts;
        }

        public void setRefreshTriggersReconnectAttempts(Integer refreshTriggersReconnectAttempts) {
            this.refreshTriggersReconnectAttempts = refreshTriggersReconnectAttempts;
        }

        public Boolean getCloseStaleConnections() {
            return closeStaleConnections;
        }

        public void setCloseStaleConnections(Boolean closeStaleConnections) {
            this.closeStaleConnections = closeStaleConnections;
        }
    }
}
