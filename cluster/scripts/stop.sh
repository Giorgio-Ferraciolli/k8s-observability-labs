#!/usr/bin/env bash
# Para o cluster preservando o estado (workloads, imagens, volumes, config do Alloy).
# Religue com up.sh, que também reabre dashboard e apps no navegador.
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
"$ROOT/cluster/scripts/dashboard.sh" stop
"$ROOT/apps/myapp-python/expose.sh" stop 2>/dev/null || true
minikube stop -p lab
