# API de Gerenciamento de Servidores

API REST em FastAPI para cadastrar servidores (hostname e IP), com observabilidade completa:
logs estruturados, métricas no Prometheus, traces no Tempo e dashboards no Grafana.

## Stack

- **API:** Python 3.14, FastAPI, Uvicorn, Pydantic
- **Métricas:** `prometheus_client`, exposto em `/metrics` no formato OpenMetrics (com exemplars)
- **Traces:** OpenTelemetry, enviados via OTLP/HTTP para o Grafana Tempo
- **Containers:** API (Dockerfile próprio), Prometheus, Tempo e Grafana, todos no Docker Compose

## Estrutura

```
.
├── app/
│   ├── main.py               # App FastAPI, middleware de logs/métricas, /metrics e frontend
│   ├── core/
│   │   ├── logging_config.py # Formato e nível dos logs
│   │   ├── metrics.py        # Métricas Prometheus (contador, latência, em andamento)
│   │   └── tracing.py        # Configuração do OpenTelemetry
│   ├── models/
│   │   └── servidor.py       # Modelo Pydantic de entrada
│   ├── routes/
│   │   └── servidores.py     # CRUD de servidores
│   └── static/
│       └── index.html        # Console web para testar os endpoints
├── monitoring/
│   ├── prometheus/prometheus.yml
│   ├── tempo/tempo.yaml
│   └── grafana/provisioning/datasources/datasources.yml
├── Dockerfile                # Imagem da API
├── docker-compose.yml
└── requirements.txt
```

## Como rodar

Tudo sobe com o Docker Compose: a API (construída pelo `Dockerfile`), Prometheus, Tempo e Grafana.

```bash
docker compose up -d --build
```

Depois de alterar o código, rode o mesmo comando para reconstruir a imagem da API.
Para ver os logs da API: `docker compose logs -f api`.

| Serviço    | Endereço                 |
|------------|--------------------------|
| API        | http://localhost:8000    |
| Swagger    | http://localhost:8000/docs |
| Prometheus | http://localhost:9090    |
| Tempo      | http://localhost:3200    |
| Grafana    | http://localhost:3000 (login padrão `admin` / `admin`) |

Os datasources Prometheus e Tempo já são criados automaticamente no Grafana.

## Endpoints

| Método | Rota                         | Descrição                  |
|--------|------------------------------|----------------------------|
| GET    | `/servidores`                | Lista todos os servidores  |
| GET    | `/servidores/{servidor_id}`  | Busca um servidor pelo ID  |
| POST   | `/servidores`                | Cria um servidor           |
| PUT    | `/servidores/{servidor_id}`  | Atualiza hostname e IP     |
| DELETE | `/servidores/{servidor_id}`  | Remove um servidor         |
| GET    | `/metrics`                   | Métricas para o Prometheus |
| GET    | `/`                          | Console web de testes      |

Corpo do POST e PUT:

```json
{
  "hostname": "server03",
  "ip": "192.168.1.12"
}
```

`hostname` deve ter de 3 a 50 caracteres e `ip` de 7 a 15. Quando o ID não existe, as rotas
de busca, atualização e exclusão retornam `404`.

> Os dados ficam em memória: tudo volta aos 2 servidores iniciais quando a API é reiniciada.

## Observabilidade

- **Logs:** cada requisição gera uma linha com método, rota, status, duração, `request_id` e `trace_id`.
- **Headers de resposta:** `X-Request-ID` e `X-Trace-ID`, para localizar a requisição nos logs e no Tempo.
- **Métricas:**
  - `api_requests_total`: total de requisições por método, rota e status
  - `api_request_duration_seconds`: histograma de latência, com o `trace_id` anexado como exemplar
  - `api_requests_in_progress`: requisições em andamento
- **Traces:** um span por requisição, mais spans manuais nas operações do "banco"
  (`buscar_no_banco`, `salvar_no_banco` etc.). O Tempo gera métricas de APM e o mapa de serviços
  e envia para o Prometheus.

No Grafana, os exemplars do gráfico de latência levam direto ao trace correspondente no Tempo.

O destino dos traces é definido pela variável `OTEL_EXPORTER_OTLP_ENDPOINT`, que no compose
aponta para `http://tempo:4318`.
