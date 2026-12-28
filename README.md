# ReconAgent

AI-assisted financial reconciliation: deterministic rules resolve the obvious matches, an LLM agent investigates
only the exceptions, and a human approves every posting.

> Status: **Phase 0** (monorepo, local infra, synthetic data generator with ground truth).
> Architecture notes and research (in Portuguese): [`docs/architecture.md`](docs/architecture.md) and [`docs/adr/`](docs/adr/).

```
bank statement / ledger / NF-e
        │
        ▼
 ingestion (idempotent, PII masked) ──► deterministic matching ──► LLM exception agent ──► human review
                                         (exact → fuzzy)            (read-only tools,        (only humans post;
                                                                     structured proposals)    append-only audit log)
```

## Monorepo layout

| Path | What |
|------|------|
| `apps/recon-api` | Spring Boot 4 + Spring Modulith API (`ingestion`, `matching`, `agent`, `review` modules) |
| `libs/recon-domain` | Framework-free domain model (`Money`, `ExceptionType`, `Resolution`, CPF/CNPJ) |
| `tools/data-generator` | Seeded synthetic dataset generator with ground truth for evals |
| `build-logic` | Gradle convention plugins |
| `gradle/libs.versions.toml` | Single version catalog |
| `compose.yaml` | Postgres 17 + pgvector (and Ollama with `--profile llm`) |
| `infra/langfuse` | Self-hosted Langfuse (LLM tracing, phase 3) |

## Requirements

- JDK 25
- Docker (Testcontainers and local infra)

> **Windows + Docker Desktop:** if integration tests hang or fail with `The pipe has been ended`,
> point Testcontainers to the Docker Desktop Linux engine pipe (the one the `desktop-linux` context uses):
> `$env:DOCKER_HOST = 'npipe:////./pipe/dockerDesktopLinuxEngine'` (PowerShell), or set it permanently as a user env var.
> In Git Bash, run `gradlew.bat` (the POSIX `gradlew` misreads a Windows `JAVA_HOME`).

## Common commands

```bash
./gradlew build                                        # compile + unit, modularity and integration tests
./gradlew :tools:data-generator:generateDevDataset     # evals/datasets/dev (seed 42, 500 cases)
./gradlew :tools:data-generator:run --args="--seed=7 --cases=100 --out=build/sample"
./gradlew :apps:recon-api:bootRun                      # starts compose.yaml automatically
./gradlew :apps:recon-api:bootTestRun                  # runs the API against a throwaway Testcontainers DB
docker compose --profile llm up -d                     # Postgres + Ollama
```

The generator writes `bank_statement.csv`, `ledger.csv`, `ground_truth.csv` and `manifest.properties`.
Each ground-truth case lists the bank and ledger lines that belong together, the exception type
(`CLEAN`, `PARTIAL_PAYMENT`, `BANK_FEE`, `GROUPED_PAYMENT`, `SPLIT_PAYMENT`, `DUPLICATE`, `FX_DIFFERENCE`,
`PAYER_MISMATCH`, `TIMING`, `NO_MATCH`, `INJECTION`), the expected resolution and the BRL difference.
