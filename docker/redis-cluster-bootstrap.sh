#!/bin/sh
# Redis Cluster: CLUSTER SLOTS / MOVED 에 내려가는 주소는 Redis 7.4+ 에서 IP 만 허용한다.
#
# 호스트에서 돌아가는 Spring JVM 은 브리지 대역(172.x 등)까지 라우팅하지 못하는 경우가 많다.
# 따라서 Compose 가 넣어 주는 host.docker.internal 게이트웨이(IP)와, 호스트에 노출된 700x/1700x 를
# announce 에 쓴다(ICMP ping 없음 — /etc/hosts 만 읽는다).

set -eu

announced_ip_from_hosts() {
  # extra_hosts 로 추가된 줄: "<ipv4>\thost.docker.internal"
  grep host.docker.internal /etc/hosts 2>/dev/null | grep -v '^[[:space:]]*#' | grep -v '::' | head -n1 |
    awk '{ print $1; exit }'
}

ANNOUNCE="$(announced_ip_from_hosts)"
if [ -z "${ANNOUNCE}" ]; then
  echo "bootstrap: host.docker.internal not found under /etc/hosts (Compose extra_hosts?)" >&2
  exit 1
fi

: "${CLUSTER_ANNOUNCE_CLIENT_PORT:?CLUSTER_ANNOUNCE_CLIENT_PORT missing}"
: "${CLUSTER_ANNOUNCE_BUS_PORT:?CLUSTER_ANNOUNCE_BUS_PORT missing}"

exec redis-server \
  --port 6379 \
  --dir /data \
  --cluster-enabled yes \
  --cluster-config-file /data/nodes.conf \
  --cluster-node-timeout 5000 \
  --appendonly yes \
  --appendfilename appendonly.aof \
  --protected-mode no \
  --cluster-announce-ip "${ANNOUNCE}" \
  --cluster-announce-port "${CLUSTER_ANNOUNCE_CLIENT_PORT}" \
  --cluster-announce-bus-port "${CLUSTER_ANNOUNCE_BUS_PORT}"
