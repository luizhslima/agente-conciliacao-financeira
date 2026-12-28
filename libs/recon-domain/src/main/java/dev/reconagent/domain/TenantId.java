package dev.reconagent.domain;

import java.util.Objects;
import java.util.UUID;

/** Identificador da empresa (tenant). Deve estar dentro de toda consulta, nunca filtrado depois. */
public record TenantId(UUID value) {

    public TenantId {
        Objects.requireNonNull(value, "value");
    }

    public static TenantId of(String value) {
        return new TenantId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
