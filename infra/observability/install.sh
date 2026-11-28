#!/usr/bin/env bash
# Instala o Grafana Alloy (chart k8s-monitoring) enviando métricas/logs/traces ao Grafana Cloud.
set -euo pipefail
cd "$(dirname "$0")"

NS=monitoring
CHART_VERSION=4.6.2

[[ -f secrets.env ]] || { echo "Crie secrets.env a partir de secrets.env.example"; exit 1; }
# shellcheck disable=SC1091
source secrets.env

kubectl create namespace "$NS" --dry-run=client -o yaml | kubectl apply -f -

mk_secret() { # nome usuario token
  kubectl -n "$NS" create secret generic "$1" \
    --from-literal=username="$2" --from-literal=password="$3" \
    --dry-run=client -o yaml | kubectl apply -f -
}
mk_secret grafana-cloud-metrics "$PROM_USER"  "$PROM_TOKEN"
mk_secret grafana-cloud-logs    "$LOKI_USER"  "$LOKI_TOKEN"
mk_secret grafana-cloud-traces  "$TEMPO_USER" "$TEMPO_TOKEN"

helm repo add grafana https://grafana.github.io/helm-charts >/dev/null 2>&1 || true
helm repo update grafana >/dev/null

helm upgrade --install k8s-monitoring grafana/k8s-monitoring \
  --version "$CHART_VERSION" -n "$NS" -f values.yaml --wait --timeout 10m

kubectl -n "$NS" get pods
