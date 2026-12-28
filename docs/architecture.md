# Arquitetura do ReconAgent: pesquisa e decisões

> Baseado na documentação de estudo `estudo-orca/docs/projeto_agente_conciliacao.md` e numa pesquisa
> feita em 2026-12-27. As decisões formais estão nos ADRs em [`docs/adr/`](adr/).

## 1. O que a aplicação precisa

Conciliação de três fontes (extrato, razão/ERP, NF-e) em três etapas:

1. **Matching determinístico** resolve a maioria dos casos a custo quase zero.
2. **Agente de LLM só nas exceções**: investiga com ferramentas somente leitura e propõe um casamento com evidências.
3. **Human-in-the-loop**: só a aprovação humana gera lançamento.

Requisitos transversais: idempotência na ingestão, audit log imutável, isolamento por tenant, mascaramento
de PII antes do LLM, evals com gabarito no CI e observabilidade de custo e latência.

## 2. Arquiteturas avaliadas

| Opção | Prós | Contras | Veredito |
|-------|------|---------|----------|
| Microsserviços (ingestão, matching, agente, revisão separados) | Escala independente | Rede, consistência distribuída e deploy multiplicados para um projeto de uma pessoa em 12–14 semanas | ❌ Prematuro |
| Monólito em camadas (controller/service/repository) | Simples | Fronteiras de domínio somem com o tempo; o agente acaba acessando o repositório do razão direto | ❌ |
| **Monólito modular (Spring Modulith) + hexagonal dentro de cada módulo** | Fronteiras verificadas em teste, eventos entre módulos, um único deploy; dá para extrair um módulo depois | Exige disciplina nos pacotes | ✅ **Escolhida** |
| Event sourcing completo | Auditoria nativa | Complexidade alta; o audit log append-only cobre a necessidade | ❌ Por ora |

### Por que monólito modular

- O Spring Modulith verifica as fronteiras com `ApplicationModules.verify()` (no teste `ModularityTests`), publica
  eventos entre módulos e permite testes de integração por módulo com `@ApplicationModuleTest`.
- As etapas do pipeline viram módulos com dependências **em um sentido só**:
  `ingestion ← matching ← agent ← review`. O módulo `agent` **não tem** dependência de escrita no razão,
  o que reforça no código a mitigação de *Excessive Agency* (OWASP LLM).
- Um artigo comparativo resume o trade-off: o Spring Modulith foca em separar o código em módulos com pouco
  setup, enquanto multi-módulos Gradle dão fronteiras reais no build. Aqui usamos **os dois**, cada um onde rende mais
  (ver §3).

### Padrões do domínio de conciliação confirmados na pesquisa

- **Matching em camadas**: exato → probabilístico/fuzzy → (eventualmente) grafo para pagamentos agrupados/fracionados.
  Ranquear candidatos é melhor que exigir igualdade estrita, que gera falsa divergência em atrasos de compensação.
- **Ingestão isolada do matching**: mudança de layout de banco não pode virar reescrita do motor de matching.
  Falhas de validação aparecem na ingestão, não como uma onda de exceções horas depois.
- **Exceção é saída de primeira classe**: classificar, preservar contexto e tornar a resolução controlada.
  Separar "compensação pendente legítima" (TIMING) de "divergência real".
- **Regras primeiro, agente nas sobras; o agente propõe e o humano aprova.** O padrão aparece em fornecedores
  (Workday, Nanonets, Aleph) e em guias de agentes: leituras rodam sozinhas, escritas passam por confirmação humana,
  e os limites ficam **nas permissões das ferramentas**, não só no prompt.
- **Workflow > agente autônomo** onde o fluxo é previsível (Anthropic, *Building Effective Agents*): o pipeline
  inteiro é um workflow determinístico; só a etapa 2 é um agente, e com limites de passos, tokens e tempo.

## 3. Estrutura do monorepo

```
recon-agent/
├── settings.gradle.kts         # inclui apps/, libs/, tools/
├── gradle/libs.versions.toml   # catálogo único de versões
├── build-logic/                # convention plugins (recon.java-library, recon.spring-boot-app, ...)
├── apps/
│   └── recon-api/              # Spring Boot 4 + Spring Modulith (único deployável)
│       └── dev.reconagent.api.{ingestion,matching,agent,review}
├── libs/
│   └── recon-domain/           # Money, ExceptionType, Resolution, TenantId, CPF/CNPJ (Java puro)
├── tools/
│   └── data-generator/         # gerador sintético com gabarito (seed fixa)
├── evals/datasets/{dev,test}/  # saída do gerador; test será congelado
├── infra/langfuse/             # compose oficial do Langfuse
├── compose.yaml                # Postgres+pgvector (+ Ollama no profile llm)
├── docs/adr/                   # decisões de arquitetura (MADR)
└── .github/workflows/ci.yml
```

Previsto para as próximas fases: `apps/review-ui` (Angular) na fase 4, `libs/recon-mcp` se o servidor MCP
for extraído, `evals/` com scripts Python de análise e `infra/terraform/` na fase 6.

Regras do monorepo:

- **Multi-projeto Gradle onde o perfil de dependências muda**: `recon-domain` não pode depender de Spring;
  o gerador é uma CLI; a API é Spring Boot. O compilador barra violações.
- **Spring Modulith dentro da API**: módulos por etapa do pipeline, verificados em teste.
- **Convention plugins em `build-logic/`** (included build) em vez de `buildSrc`: é a opção que a documentação
  do Gradle recomenda para builds multi-projeto. O catálogo é lido pelo `settings.gradle.kts` do próprio
  `build-logic`, o que contorna o problema conhecido de `libs` não resolver lá dentro.
- **BOM do Spring Boot como plataforma em todo projeto**: JUnit, AssertJ e Jackson ficam alinhados até nos
  projetos sem Spring.

## 4. Versões adotadas (verificadas em 2026-12-27)

| Componente | Versão | Observação |
|-----------|--------|------------|
| Java | 25 (LTS) | Virtual threads ligadas na API |
| Gradle | 9.9.4 | Configuration cache e build cache ligados |
| Spring Boot | 4.2.1 | Gerado via start.spring.io |
| Spring Modulith | 2.2.0 | |
| Spring AI | 2.1.1 | Entra na fase 2. A linha 2.0 ficou GA em 12/06/2026, com MCP Java SDK 2.x, Streamable HTTP como transporte padrão e `@McpTool` no core |
| PostgreSQL + pgvector | 17 | Imagem `pgvector/pgvector:pg17` |
| Datafaker | 3.0.0 | Locale pt-BR, seed fixa |

Ponto de atenção do Spring AI 2.x: o *structured output* ganhou um advisor de validação com retry. Ele melhora a
taxa de sucesso, mas não garante saída correta, então a validação por schema continua no nosso código
(e nos evals).

## 5. Próximos passos (fase 1)

1. Parsers CSV e OFX no módulo `ingestion`, com tokenização de CPF/CNPJ e gravação idempotente.
2. Matching exato e fuzzy no módulo `matching`, com o motor de regras em Java puro.
3. Avaliador em código que compara a saída com o `ground_truth.csv` e gera a **métrica da baseline sem LLM**.

## Fontes

- [Spring AI 2.0 Goes GA (Visual Studio Magazine)](https://visualstudiomagazine.com/articles/2026/06/29/spring-ai-2-0-goes-ga-giving-java-developers-a-more-mature-ai-app-stack.aspx)
- [Spring AI 2.0 Review: Structured Output & Tool Calling](https://rusanau.me/blog/spring-ai-2-reliability/)
- [Build an MCP Server with Spring AI 2.0](https://ankurm.com/spring-ai-2-0-mcp-server-streamable-http/)
- [Spring AI vs LangChain4j vs Google ADK (2026)](https://www.beri.net/article/spring-ai-vs-langchain4j-vs-google-adk-java-agent-framework-2026)
- [Spring Modulith: documentação de referência](https://docs.spring.io/spring-modulith/reference/)
- [Spring Modulith vs multi-module projects](https://dev.to/tleipzig/spring-modulith-vs-multi-module-projects-advantages-and-disadvantages-55l)
- [Modularization the easy way: Spring Modulith + hexagonal (codecentric)](https://www.codecentric.de/en/knowledge-hub/blog/modularization-the-easy-way-spring-modulith-with-kotlin-and-hexagonal-architecture)
- [Building modular monoliths with Kotlin and Spring (JetBrains)](https://blog.jetbrains.com/kotlin/2026/02/building-modular-monoliths-with-kotlin-and-spring/)
- [Gradle: convention plugins](https://docs.gradle.org/userguide/implementing_gradle_plugins_convention.html) e [version catalogs](https://docs.gradle.org/current/userguide/version_catalogs.html)
- [Gradle forum: `libs` em build-logic](https://discuss.gradle.org/t/need-help-with-convention-plugins-and-version-catalog/50955)
- [Hyperswitch: reconciliation architecture](https://docs.hyperswitch.io/about-hyperswitch/payments-modules/reconciliation-product/architecture)
- [Hyperswitch: why enterprise payment reconciliation breaks at scale](https://hyperswitch.io/blog/why-enterprise-payment-reconciliation-breaks-at-scale)
- [The matching problem no one talks about](https://dev.to/kingsleyonoh/the-matching-problem-no-one-talks-about-3cee)
- [Workday: match exceptions with AI bank reconciliation](https://doc.workday.com/admin-guide/en-us/financial-management/cash/bank-account-reconciliation-processing/match-exceptions-with-ai-bank-reconciliation.html)
- [Composio: AI for finance, reconciliation](https://composio.dev/blog/ai-for-finance-automate-reconciliation-reports-and-invoices)
- [Aleph: AI bank reconciliation agent](https://www.getaleph.com/answers/ai-bank-reconciliation-agent)
- [Anthropic: Building Effective Agents](https://www.anthropic.com/engineering/building-effective-agents)

> Boa parte das fontes de domínio são blogs de fornecedores. Use-as como padrões de design, não como benchmarks.
> Não há estudos independentes de precisão ou custo de conciliação com LLM, e é exatamente isso que os evals
> deste projeto vão medir.
