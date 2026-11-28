#!/usr/bin/env bash
# APAGA o cluster (zera tudo). Útil para testar se o repo reconstrói do zero.
read -rp "Apagar o cluster 'lab'? [s/N] " r
[[ "$r" =~ ^[sS]$ ]] && minikube delete -p lab
