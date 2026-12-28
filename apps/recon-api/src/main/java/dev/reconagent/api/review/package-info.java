/**
 * Etapa 3: fila human-in-the-loop. Só a aprovação humana gera lançamento.
 *
 * <p>Toda proposta e decisão vai para o audit log append-only, com a versão do prompt e do modelo.
 */
@ApplicationModule(displayName = "Revisão humana", allowedDependencies = {"matching", "agent"})
package dev.reconagent.api.review;

import org.springframework.modulith.ApplicationModule;
