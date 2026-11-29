#!/usr/bin/env bash
# Sobe (ou religa) o cluster de estudo
# Recursos são POR NÓ. Cluster de 1 nó com 8 GB (o WSL tem ~11.7 GB; sobra folga para o host).
# Para mudar memória/CPU de um cluster existente é preciso recriá-lo (down.sh + up.sh).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
NODES=1
CPUS=4
MEMORY=8g

minikube start -p lab --driver=docker --nodes="$NODES" --cpus="$CPUS" --memory="$MEMORY"
for a in ingress metrics-server dashboard; do minikube addons enable "$a" -p lab; done
kubectl get nodes -o wide

# Religa os acessos pelo navegador (port-forward/proxy não sobrevivem a um stop).
echo "Aguardando workloads ficarem prontos..."
kubectl wait --for=condition=Available deploy --all -A --timeout=300s >/dev/null || true
"$ROOT/cluster/scripts/dashboard.sh"
for app in myapp-python gfcoin-shop projeto-fastapi; do
  if kubectl get ns "$app" >/dev/null 2>&1; then
    "$ROOT/apps/$app/expose.sh"
  fi
done
