# Langfuse (self-hosted)

`docker-compose.yml` é a cópia do compose oficial do Langfuse
(<https://github.com/langfuse/langfuse/blob/main/docker-compose.yml>), baixada em 2026-12-27.
Ele sobe web, worker, ClickHouse, Redis, MinIO e um Postgres próprio, separado do Postgres da aplicação.

```bash
# Antes de subir, troque os valores marcados com "# CHANGEME" no arquivo.
docker compose -f infra/langfuse/docker-compose.yml -p langfuse up -d
# UI: http://localhost:3000
```

Portas usadas no host: 3000 (UI), 3030, 5432 (Postgres do Langfuse), 6379, 8123, 9000, 9090 e 9091.
Por isso o Postgres da aplicação fica na 5433.

Na fase 3, a API vai exportar traces OTLP para `http://localhost:3000/api/public/otel`.
Se a máquina estiver pesada, uma alternativa é usar o Langfuse Cloud (plano gratuito) nas fases iniciais.
