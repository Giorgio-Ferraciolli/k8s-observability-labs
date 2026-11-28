#!/usr/bin/env bash
# Expõe o Kubernetes Dashboard em uma URL fixa, acessível do navegador do Windows
# (o WSL2 encaminha o localhost para o Windows).
# Uso: ./dashboard.sh        -> sobe em background
#      ./dashboard.sh stop   -> derruba o proxy
set -euo pipefail
PORT=8001
URL="http://localhost:${PORT}/api/v1/namespaces/kubernetes-dashboard/services/http:kubernetes-dashboard:/proxy/"
LOG=/tmp/k8s-dashboard-proxy.log

if [[ "${1:-}" == "stop" ]]; then
  pkill -f "kubectl proxy --port=${PORT}" && echo "Proxy parado." || echo "Proxy não estava rodando."
  exit 0
fi

if ! pgrep -f "kubectl proxy --port=${PORT}" >/dev/null; then
  setsid nohup kubectl proxy --port="${PORT}" --context lab >"$LOG" 2>&1 &
  sleep 2
fi
echo "Dashboard: $URL"
