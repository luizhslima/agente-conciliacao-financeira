/**
 * Etapa 1: casamento exato e por regras fuzzy (tolerância de data e valor, similaridade de nome).
 *
 * <p>Resolve a maioria dos casos a custo zero; o residual vira exceção para o agente.
 */
@ApplicationModule(displayName = "Matching determinístico", allowedDependencies = {"ingestion"})
package dev.reconagent.api.matching;

import org.springframework.modulith.ApplicationModule;
