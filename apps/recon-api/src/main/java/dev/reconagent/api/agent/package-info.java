/**
 * Etapa 2: agente de LLM que investiga as exceções com ferramentas somente leitura (via MCP)
 * e devolve uma proposta estruturada: tipo de exceção, match, confiança e evidências.
 *
 * <p>O agente nunca escreve no razão. Limites de passos, tokens e tempo por exceção.
 */
@ApplicationModule(displayName = "Agente de exceções", allowedDependencies = {"ingestion", "matching"})
package dev.reconagent.api.agent;

import org.springframework.modulith.ApplicationModule;
