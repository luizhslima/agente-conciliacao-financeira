package dev.reconagent.domain;

/** Desfecho esperado (gabarito) ou proposto (agente) para um caso de conciliação. */
public enum Resolution {
    /** Os lançamentos casam sem diferença. */
    MATCH,
    /** Os lançamentos casam, mas há diferença a justificar (tarifa, câmbio, parcial). */
    MATCH_WITH_DIFFERENCE,
    /** Não há casamento seguro: vai para a fila de revisão humana. */
    FLAG_FOR_REVIEW
}
