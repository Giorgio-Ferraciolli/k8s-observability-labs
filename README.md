# Lab Kubernetes (minikube)

Cluster de estudo no WSL2 usando o **Docker Engine nativo do WSL** como driver (não o Docker Desktop).

> **Monitoramento desativado (2026-12-08).** O Alloy (`k8s-monitoring`) foi desinstalado, o namespace `monitoring` e a CRD `alloys.collectors.grafana.com` foram removidos e o `infra/observability/secrets.env` está em branco. Os apps estão com o envio OpenTelemetry desligado: variáveis marcadas `MONITORAMENTO DESATIVADO` em `apps/*/base/`. Para reativar com um Grafana Cloud novo:
> 1. Preencha `infra/observability/secrets.env` e atualize as URLs em `infra/observability/values.yaml` (hoje apontam para a stack antiga).
> 2. Rode `./infra/observability/install.sh`.
> 3. Remova as variáveis `MONITORAMENTO DESATIVADO` dos três apps e rode `kubectl apply -k apps/<app>/overlays/lab`.

## Ambiente
| Item | Valor |
|---|---|
| minikube | v1.39.0 (`~/.local/bin/minikube`) |
| kubectl | v1.37.3 (`~/.local/bin/kubectl`) |
| helm | v4.3.2 (`~/.local/bin/helm`) |
| Kubernetes | v1.37.0 (runtime containerd) |
| Perfil | `lab`: 1 nó, 4 CPUs, 8 GB (WSL tem ~11.7 GB) |
| Addons | ingress, metrics-server, dashboard, storage-provisioner |

Recursos são definidos em `cluster/scripts/up.sh`. Para alterar memória/CPU é preciso recriar o cluster (`down.sh` + `up.sh`).

> Com o driver docker, `kubectl describe node` mostra a memória total do WSL. O limite real é o do container (`docker inspect lab --format '{{.HostConfig.Memory}}'`).

### Instalar minikube/kubectl do zero (sem sudo)
```bash
curl -fsSLo ~/.local/bin/minikube https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64
curl -fsSLo ~/.local/bin/kubectl "https://dl.k8s.io/release/$(curl -fsSL https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
chmod +x ~/.local/bin/minikube ~/.local/bin/kubectl
```

## Comandos
| Ação | Comando |
|---|---|
| Subir / religar | `./cluster/scripts/up.sh` |
| Parar (mantém estado) | `./cluster/scripts/stop.sh` |
| Apagar tudo | `./cluster/scripts/down.sh` |
| Dashboard no navegador | `./cluster/scripts/dashboard.sh` (parar: `dashboard.sh stop`) |
| Apps no navegador | sobem junto com o `up.sh`: myapp-python em :8080, gfcoin-shop em :8081, projeto-fastapi em :8082 |
| Acessar Services do Windows | `./cluster/scripts/tunnel.sh` (terminal separado) |
| Status | `minikube status -p lab` |
| Alloy → Grafana Cloud (**desativado**) | `./infra/observability/install.sh` (requer `infra/observability/secrets.env`, ver `.example`) |

## Dashboard
`./cluster/scripts/dashboard.sh` sobe um `kubectl proxy` em background na porta 8001. Abra no navegador do Windows:

http://localhost:8001/api/v1/namespaces/kubernetes-dashboard/services/http:kubernetes-dashboard:/proxy/

O proxy não volta sozinho depois de reiniciar o WSL ou recriar o cluster. Nesses casos, rode o script de novo.

## Apps
### myapp-python (FastAPI + frontend de teste GET/POST)
Código em `apps/myapp-python/src`, manifests Kustomize em `apps/myapp-python/base` + `overlays/lab` (namespace `myapp-python`).

```bash
# build da imagem direto no minikube (sem registry) + deploy
minikube -p lab image build -t myapp-python:0.2.0 apps/myapp-python/src
kubectl apply -k apps/myapp-python/overlays/lab
./apps/myapp-python/expose.sh          # http://localhost:8080 (Swagger em /docs)
```
Ao mudar o código: suba a tag (ex. `0.2.1`) no build e em `overlays/lab/kustomization.yaml`, aplique de novo e rode o `expose.sh` (o port-forward cai quando o pod é recriado).
Fica com 1 réplica de propósito: os dados são guardados em memória e se perdem quando o pod reinicia.
Observabilidade (Grafana Cloud):
- **Traces e métricas**: auto-instrumentação OpenTelemetry (`opentelemetry-instrument` no Dockerfile, sem mudar o `app.py`), enviando via OTLP HTTP ao `k8s-monitoring-alloy-receiver.monitoring:4318`. Configuração pelas variáveis `OTEL_*` em `base/deployment.yaml`. No Tempo: `{resource.service.name="myapp-python"}`.
- **Logs**: coletados do stdout do pod pelo `alloy-logs` (`{cluster="lab", namespace="myapp-python"}`). O export de logs via OTLP está desligado para não duplicar.
- Probes são TCP para não gerar traces a cada 10s.

### gfcoin-shop (Spring Boot 3 / Java 21 + PostgreSQL 16)
E-commerce simulado com a moeda GFCoin. Projeto original em `apps/gfcoin-shop/app` (ver o README de lá), manifests em `apps/gfcoin-shop/base` + `overlays/lab` (namespace `gfcoin-shop`).

```bash
# 1ª vez: senha do banco (fica fora do git)
cp apps/gfcoin-shop/overlays/lab/secrets.env.example apps/gfcoin-shop/overlays/lab/secrets.env
#   e preencha POSTGRES_PASSWORD (ex.: openssl rand -hex 16)

minikube -p lab image build -t gfcoin-shop:1.0.0 apps/gfcoin-shop/app   # build Maven multi-stage, ~2 min
kubectl apply -k apps/gfcoin-shop/overlays/lab
./apps/gfcoin-shop/expose.sh    # http://localhost:8081  (login demo: alice/senha123, bob/senha123)
```
- **PostgreSQL**: StatefulSet `gfcoin-db` com PVC de 2Gi. O app espera o banco num initContainer, equivalente ao `depends_on` do compose.
- **Fotos**: PVC `gfcoin-uploads` (1Gi) em `/uploads`. Como o volume é RWO, o app roda com 1 réplica e estratégia `Recreate`.
- Banco e fotos **persistem** entre restarts de pod e `stop.sh`/`up.sh`. Para zerar: `kubectl delete ns gfcoin-shop`.
- Roda como o usuário não-root da imagem (uid 999).
- **Traces e métricas**: agente Java do OpenTelemetry (v2.34.0), injetado sem mudar a imagem. Um initContainer copia o `javaagent.jar` da imagem `autoinstrumentation-java` para um `emptyDir`, e a JVM o carrega via `JAVA_TOOL_OPTIONS`. Ele envia ao `k8s-monitoring-alloy-receiver:4318`. Traces incluem as queries no PostgreSQL. No Tempo: `{resource.service.name="gfcoin-shop"}`. Para trocar a versão, mude a tag da imagem do initContainer em `base/app.yaml`.
- **Logs**: coletados do stdout pelo `alloy-logs` (`{cluster="lab", namespace="gfcoin-shop"}`). O export de logs via OTLP está desligado para não duplicar.
- As probes são TCP, para não gerar traces a cada 10s.

### projeto-fastapi (API de Gerenciamento de Servidores, Python 3.14)
CRUD de servidores (hostname/IP) já instrumentado pelo próprio código: OpenTelemetry (traces), `prometheus_client` (`/metrics` com exemplars) e logs com `trace_id`. Projeto original em `apps/projeto-fastapi/app` (cópia de `/home/python/projeto-fastapi`, sem `.venv`), manifests em `base/` + `overlays/lab` (namespace `projeto-fastapi`, Deployment/Service `api-servidores`).

```bash
# O .dockerignore do projeto lista o próprio Dockerfile, e o "minikube image build" não aceita isso.
# Por isso o build é feito no Docker do WSL e a imagem é carregada no minikube:
docker build -t api-servidores:1.0.0 apps/projeto-fastapi/app
minikube -p lab image load api-servidores:1.0.0
kubectl apply -k apps/projeto-fastapi/overlays/lab
./apps/projeto-fastapi/expose.sh    # http://localhost:8082 (Swagger em /docs)
```
- O Prometheus, o Tempo e o Grafana do `docker-compose.yml` **não** sobem no cluster. O Alloy faz esse papel e envia ao Grafana Cloud:
  - **Traces**: `OTEL_EXPORTER_OTLP_ENDPOINT` aponta para o `k8s-monitoring-alloy-receiver:4318`, no lugar de `tempo:4318`. No Tempo: `{resource.service.name="api-servidores"}`.
  - **Métricas**: o `alloy-metrics` coleta o `/metrics` a cada 15s, por causa das annotations `k8s.grafana.com/scrape` no pod. Ex.: `api_requests_total{namespace="projeto-fastapi"}`.
  - **Logs**: `{cluster="lab", namespace="projeto-fastapi"}`.
- As probes usam `/metrics`, que o app já ignora no tracing e nas próprias métricas, então não geram ruído.
- Fica com 1 réplica porque os dados ficam em memória e voltam aos 2 servidores iniciais a cada restart.
- Roda como `appuser` (uid 1000), com root filesystem somente leitura e sem capabilities.

## Acesso a serviços pelo navegador do Windows
O IP do minikube (`minikube ip`, 192.168.49.2) não é acessível direto do Windows. Use:
- `minikube tunnel -p lab` → LoadBalancer/ingress em 127.0.0.1
- `minikube service <svc> --url -p lab`
- `kubectl port-forward svc/<svc> 8080:80` → http://localhost:8080

## Estrutura
- `cluster/`  criação e ciclo de vida do cluster
- `infra/`    componentes de plataforma (values.yaml do Helm por componente)
- `apps/`     aplicações de teste (Kustomize: base + overlays)
- `namespaces/` namespaces, quotas, RBAC *(a criar)*
- `helm/`     charts próprios *(a criar)*
- `manifests-soltos/` exercícios rápidos *(a criar)*
- `docs/`     anotações e troubleshooting *(a criar)*
