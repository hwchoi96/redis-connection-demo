# redis_demo

Spring Boot 애플리케이션에서 **Redis Standalone**과 **Redis Cluster**를 동시에 쓰는 예제입니다.  
Spring Data Redis(Lettuce)와 Redisson을 각각 Standalone / Cluster 용으로 나누어 구성합니다.

- **Java 21**, **Spring Boot 4.x**, **Gradle**
- **API 문서**: [Swagger UI](http://localhost:8080/swagger-ui.html) (기본 포트 기준), OpenAPI JSON은 `/v3/api-docs`

---

## 사전 요구 사항

- JDK 21
- Docker / [Docker Compose](https://docs.docker.com/compose/) (Redis 로컬 실행용)

---

## Redis(Docker) 올리기

Compose 정의는 **`docker/docker-compose.yml`**에 있습니다.  
프로젝트 루트의 **`docker-compose.yml`**은 이 파일을 `include`만 하므로, **어느 쪽에서든** 아래처럼 실행할 수 있습니다.

```bash
# 프로젝트 루트에서
docker compose up -d
```

또는:

```bash
cd docker
docker compose up -d
```

### 네트워크·볼륨

- **네트워크**: `redis-demo` 브리지 하나에 **Standalone, 클러스터 6노드, init** 을 모두 연결한다. 노드 간 `redis-c1` … 호스트명으로 통신한다.
- **볼륨**: 클러스터 노드마다 `redis-cluster-N-data` → 컨테이너 `/data` (슬롯 설정·AOF). Standalone 은 `redis-standalone-data` → `/data`.
- 토폴로지를 완전히 초기화할 때: `docker compose down -v` 후 다시 `up`.

### 구성 요약

| 구분 | 호스트 포트 | 설명 |
|------|-------------|------|
| Standalone | `6380` | 단일 인스턴스 |
| Cluster (클라이언트) | `7001` ~ `7006` | 노드별 시드·접속용 |
| Cluster bus | `17001` ~ `17006` | 노드 간 클러스터 버스(내부용, 포트만 열어 둠) |

- **`redis-cluster-bootstrap.sh`**: 컨테이너 기동 시 Redis 7.4+ 요구사항에 맞게 **announce IP**를 잡습니다.  
  Mac/Windows Docker Desktop에서 **호스트 JVM**이 `CLUSTER SLOTS` 이후에도 붙을 수 있도록, `/etc/hosts`의 **`host.docker.internal`**(게이트웨이 IP)과 호스트에 매핑된 **`700x` / `1700x`**를 announce에 사용합니다.
- **`redis-cluster-init`**: 6노드가 준비되면 `redis-cli --cluster create`로 클러스터를 만듭니다. 이미 `cluster_state:ok`이면 생성은 건너뜁니다.

### 상태·로그

```bash
docker compose ps
docker compose logs -f
```

클러스터만 빠르게 확인:

```bash
docker exec redis-cluster-1 redis-cli cluster info
docker exec redis-cluster-1 redis-cli cluster nodes
```

### 종료

```bash
docker compose down
```

기본 설정에는 **데이터 볼륨이 없습니다**. 컨테이너를 지우면 Redis 데이터도 함께 사라집니다.

### 클러스터가 꼬였을 때

노드 설정이 남아 충돌할 수 있으므로, 스택을 내리고 다시 올립니다.

```bash
docker compose down
docker compose up -d
```

---

## Spring 애플리케이션 실행

```bash
./gradlew bootRun
```

기본 HTTP 포트는 **8080**입니다(`application.yaml`에 별도 `server.port`가 없을 때).

### 설정(`application.yaml`)

Redis 접속은 모두 **`app.redis.*`** 아래에 둡니다.

- **Standalone**: `app.redis.standalone.host` / `port` / `database`(필수) — Docker 기본은 `localhost:6380`
- **Cluster**: `app.redis.cluster.nodes` — Docker 기본은 시드로 `localhost:7001` 한 개만 있어도 됩니다. 이후 토폴로지는 Lettuce가 따라갑니다.
- **Lettuce 클러스터**: `connect-timeout`, `command-timeout`, `validate-cluster-node-membership`, `topology-refresh` 등은 로컬 Docker·게이트웨이 IP 환경에 맞게 조정해 두었습니다.

운영 환경에서는 `validate-cluster-node-membership`을 다시 켜는 것을 검토하세요.

---

## HTTP API 예시

기본 URL: `http://localhost:8080`

| 구분 | 메서드 | 경로 | 본문(예) |
|------|--------|------|----------|
| Standalone | `GET` | `/standalone/redis/{key}` | — |
| Standalone | `PUT` | `/standalone/redis/{key}` | `{"value":"hello","ttlSeconds":60}` (ttl 생략 가능) |
| Standalone | `DELETE` | `/standalone/redis/{key}` | — |
| Cluster | `GET` | `/cluster/redis/{key}` | — |
| Cluster | `PUT` | `/cluster/redis/{key}` | 위와 동일 |
| Cluster | `DELETE` | `/cluster/redis/{key}` | — |

---

## 문제 해결

### `Unable to connect to Redis` / 연결 거절

- Docker 스택이 떠 있는지 확인: `docker compose ps`
- Standalone만 쓸 때는 **6380**, 클러스터 API는 **7001~7006**이 열려 있어야 합니다.

### 클러스터만 타임아웃 (`192.168.65.254:7001` 등)

Docker 가 announce 한 **게이트웨이 IP**로 Lettuce 가 붙으려다 실패하는 경우가 많습니다.  
`application.yaml`에 **`app.redis.cluster.client-connect-host: localhost`** 가 있으면, 토폴로지에서 받은 호스트를 **localhost**로 바꾸고 포트 **700x**는 그대로 씁니다.

- **VPN**이 Docker 게이트웨이 대역을 막아도 위 설정으로 우회되는 경우가 많습니다.
- 그래도 안 되면 `app.redis.cluster.lettuce.connect-timeout` / `command-timeout` 조정.

### `redis-cli`가 없을 때

호스트에 CLI가 없으면 컨테이너 안에서 실행합니다.

```bash
docker exec redis-cluster-1 redis-cli -p 6379 ping
docker exec redis-standalone redis-cli -p 6379 ping
```

---

## 빌드·테스트

```bash
./gradlew build
./gradlew test
```
