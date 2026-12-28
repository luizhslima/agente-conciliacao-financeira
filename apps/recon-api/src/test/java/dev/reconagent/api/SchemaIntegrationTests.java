package dev.reconagent.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SchemaIntegrationTests {

    @Autowired
    JdbcClient jdbc;

    UUID tenant;
    UUID batch;

    @BeforeEach
    void setUp() {
        tenant = UUID.randomUUID();
        batch = UUID.randomUUID();
        jdbc.sql("insert into tenant (id, name) values (?, ?)").params(tenant, "Empresa Teste").update();
        jdbc.sql("""
                insert into import_batch (id, tenant_id, source_type, source_format, file_name, content_sha256)
                values (?, ?, 'BANK_STATEMENT', 'CSV', 'extrato.csv', ?)""")
                .params(batch, tenant, "a".repeat(64)).update();
    }

    @Test
    void auditLogAceitaInsertMasRecusaUpdateEDelete() {
        jdbc.sql("insert into audit_log (tenant_id, actor, action, entity_type, entity_id) values (?, 'system', 'IMPORT', 'batch', ?)")
                .params(tenant, batch.toString()).update();

        assertThatThrownBy(() -> jdbc.sql("update audit_log set action = 'X' where tenant_id = ?").param(tenant).update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.sql("delete from audit_log where tenant_id = ?").param(tenant).update())
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("append-only");
    }

    @Test
    void reimportarOMesmoArquivoEhBloqueado() {
        assertThatThrownBy(() -> jdbc.sql("""
                insert into import_batch (id, tenant_id, source_type, source_format, file_name, content_sha256)
                values (?, ?, 'BANK_STATEMENT', 'CSV', 'extrato-copia.csv', ?)""")
                .params(UUID.randomUUID(), tenant, "a".repeat(64)).update())
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void mesmoValorEDataComIdsDiferentesSaoAceitos() {
        // Duplicidade real no extrato precisa chegar ao matching para virar exceção DUPLICATE.
        insertBankTx("BTX-1");
        insertBankTx("BTX-2");
        assertThatThrownBy(() -> insertBankTx("BTX-1")).isInstanceOf(DuplicateKeyException.class);

        Integer count = jdbc.sql("select count(*) from bank_transaction where tenant_id = ?").param(tenant)
                .query(Integer.class).single();
        assertThat(count).isEqualTo(2);
    }

    @Test
    void pgvectorEstaDisponivel() {
        String version = jdbc.sql("select extversion from pg_extension where extname = 'vector'").query(String.class).single();
        assertThat(version).isNotBlank();
    }

    private void insertBankTx(String externalId) {
        jdbc.sql("""
                insert into bank_transaction (id, tenant_id, batch_id, bank_account, external_id, booking_date, amount, currency, description)
                values (?, ?, ?, '0001-12345', ?, date '2026-11-10', 996.50, 'BRL', 'PIX RECEBIDO ACME')""")
                .params(UUID.randomUUID(), tenant, batch, externalId).update();
    }
}
