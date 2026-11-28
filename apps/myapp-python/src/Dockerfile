FROM python:3.12-slim

# Evita arquivos .pyc e ativa logs em tempo real no stdout
ENV PYTHONDONTWRITEBYTECODE=1
ENV PYTHONUNBUFFERED=1
ENV PORT=8000

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

EXPOSE 8000

# opentelemetry-instrument aplica a auto-instrumentação (FastAPI) sem alterar o app.py.
# Destino e opções vêm de variáveis OTEL_* (definidas no Deployment do Kubernetes).
CMD ["sh", "-c", "opentelemetry-instrument uvicorn app:app --host 0.0.0.0 --port ${PORT}"]
