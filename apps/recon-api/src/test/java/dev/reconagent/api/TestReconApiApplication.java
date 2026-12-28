package dev.reconagent.api;

import org.springframework.boot.SpringApplication;

/** Roda a API localmente com Postgres em Testcontainers: ./gradlew :apps:recon-api:bootTestRun */
public class TestReconApiApplication {

    public static void main(String[] args) {
        SpringApplication.from(ReconApiApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
