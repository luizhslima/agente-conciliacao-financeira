# ADR-0002: Matching determinístico antes do LLM; o agente só propõe

- **Status:** aceito
- **Data:** 2026-12-27

## Contexto

A conciliação tem gabarito e erro custa dinheiro. A maior parte dos casos (mesmo valor, data próxima,
referência identificável) é resolvida por regras. O trabalho caro são as exceções: parcial, tarifa,
agrupado, fracionado, duplicidade, câmbio, pagador diferente, atraso e ausência de documento.

## Decisão

1. **Etapa 1 determinística** (exato → fuzzy) roda sempre antes do LLM. Só o residual vai para o agente.
2. **O agente só tem ferramentas de leitura** mais `propose_match` e `flag_exception`. Nenhuma ferramenta escreve
   no razão; a restrição fica nas permissões das ferramentas e nas dependências dos módulos, não só no prompt.
3. **Só a aprovação humana gera lançamento** (módulo `review`). Toda proposta e decisão vai para o
   `audit_log` append-only, protegido por trigger no banco.
4. **Descrições de PIX e TED são dados não confiáveis**: entram delimitadas no prompt e nunca como instrução. Os casos
   `INJECTION` do gerador medem isso.
5. **A métrica da baseline sem LLM é obrigatória** (fase 1). O agente precisa provar ganho de recall sem
   perder precisão (≥ 0,95), a um custo medido por 1.000 transações.

## Consequências

- Custo e latência do LLM ficam proporcionais às exceções, não ao volume total.
- O gabarito do gerador permite medir separadamente a contribuição das regras e a do agente.
- Ajustes de regra e de prompt são comparáveis no mesmo dataset de dev; o de test fica congelado para o gate do CI.
