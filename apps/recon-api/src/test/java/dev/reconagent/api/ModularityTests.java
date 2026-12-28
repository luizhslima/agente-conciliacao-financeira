package dev.reconagent.api;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/** Falha o build se um módulo acessar outro fora das dependências declaradas em package-info.java. */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(ReconApiApplication.class);

    @Test
    void verificaFronteirasDosModulos() {
        modules.verify();
    }

    @Test
    void geraDocumentacaoDosModulos() {
        // Diagramas C4/PlantUML em build/spring-modulith-docs.
        new Documenter(modules).writeDocumentation();
    }
}
