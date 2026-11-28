#!/usr/bin/env bash
# Expõe o gfcoin-shop em http://localhost:8081 (acessível do navegador do Windows).
# Uso: ./expose.sh        -> sobe o port-forward em background
#      ./expose.sh stop   -> derruba
# Obs.: o port-forward cai se o pod for recriado (novo deploy/restart). Rode de novo nesse caso.
set -euo pipefail
PORT=8081
PATTERN="port-forward -n gfcoin-shop svc/gfcoin-shop ${PORT}:80"
LOG=/tmp/gfcoin-shop-port-forward.log

if [[ "${1:-}" == "stop" ]]; then
  pkill -f "$PATTERN" && echo "Port-forward parado." || echo "Port-forward não estava rodando."
  exit 0
fi

if ! pgrep -f "$PATTERN" >/dev/null; then
  setsid nohup kubectl $PATTERN --context lab >"$LOG" 2>&1 &
  sleep 2
fi
echo "gfcoin-shop: http://localhost:${PORT}"
