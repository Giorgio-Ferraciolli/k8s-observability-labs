#!/usr/bin/env bash
# Expõe o projeto-fastapi (api-servidores) em http://localhost:8082 (acessível do navegador do Windows).
# Uso: ./expose.sh        -> sobe o port-forward em background
#      ./expose.sh stop   -> derruba
# Obs.: o port-forward cai se o pod for recriado (novo deploy/restart). Rode de novo nesse caso.
set -euo pipefail
PORT=8082
PATTERN="port-forward -n projeto-fastapi svc/api-servidores ${PORT}:80"
LOG=/tmp/projeto-fastapi-port-forward.log

if [[ "${1:-}" == "stop" ]]; then
  pkill -f "$PATTERN" && echo "Port-forward parado." || echo "Port-forward não estava rodando."
  exit 0
fi

if ! pgrep -f "$PATTERN" >/dev/null; then
  setsid nohup kubectl $PATTERN --context lab >"$LOG" 2>&1 &
  sleep 2
fi
echo "api-servidores: http://localhost:${PORT}"
echo "Swagger:        http://localhost:${PORT}/docs"
