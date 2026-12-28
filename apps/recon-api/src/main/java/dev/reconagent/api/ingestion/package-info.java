/**
 * Etapa 0: parse de OFX, CSV e CNAB 240, normalização, mascaramento de PII e gravação idempotente.
 *
 * <p>Publica eventos de lote importado; não conhece os módulos seguintes.
 */
@ApplicationModule(displayName = "Ingestão", allowedDependencies = {})
package dev.reconagent.api.ingestion;

import org.springframework.modulith.ApplicationModule;
