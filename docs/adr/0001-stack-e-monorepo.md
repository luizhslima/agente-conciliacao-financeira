# ADR-0001: Stack e estrutura de monorepo

- **Status:** aceito
- **Data:** 2026-12-27

## Contexto

O ReconAgent é o projeto principal de portfólio de AI Engineer, com 12 a 14 semanas a cerca de 6 h/semana.
Ele precisa demonstrar IA enterprise em Java, evals no CI e segurança de agentes. A aplicação vai reunir
uma API, um gerador de dados sintéticos, uma UI de revisão (Angular, fase 4), scripts de análise de evals
(Python, opcional) e infraestrutura (Terraform, fase 6).

## Decisão

1. **Java 25 + Spring Boot 4.2 + Spring AI 2.1** no core, conforme a documentação de estudo.
   O LangChain4j fica como alternativa; o Spring AI vence pela integração com Boot, Micrometer e MCP.
2. **Monorepo Gradle (Kotlin DSL) multi-projeto**, organizado em `apps/`, `libs/` e `tools/`:
   - `apps/recon-api`: único deployável.
   - `libs/recon-domain`: modelo de domínio em Java puro, compartilhado com o gerador e os evals.
   - `tools/data-generator`: CLI do gerador sintético.
3. **Convention plugins em `build-logic/`** e **catálogo de versões único** (`gradle/libs.versions.toml`).
4. **Monólito modular com Spring Modulith** dentro da API, com um módulo por etapa do pipeline
   (`ingestion`, `matching`, `agent`, `review`) e dependências declaradas em `package-info.java`.
5. **PostgreSQL 17 + pgvector** como banco único (transacional + similaridade).
6. **Ollama** local em dev e testes; API da Claude ou da OpenAI em produção.

## Alternativas consideradas

- **Python (FastAPI + Pydantic):** prototipa mais rápido, mas perde o diferencial enterprise. Pode virar um port
  enxuto da etapa 2 depois.
- **Microsserviços:** custo operacional desproporcional ao tamanho do projeto.
- **Maven:** funciona, mas convention plugins e version catalogs do Gradle escalam melhor num monorepo
  com projetos de perfis diferentes.
- **Turborepo/Nx na raiz:** só valeriam com vários projetos JS. Quando a UI Angular entrar, o Gradle pode
  orquestrar o build dela com um plugin Node ou um job separado no CI.

## Consequências

- O compilador impede que `recon-domain` dependa de Spring, e o `ModularityTests` impede que, por exemplo,
  o módulo `agent` acesse o módulo `review`.
- Extrair um módulo para um serviço próprio no futuro é mecânico: as fronteiras já existem.
- O build exige JDK 25 e Docker (Testcontainers) para rodar a suíte completa.
