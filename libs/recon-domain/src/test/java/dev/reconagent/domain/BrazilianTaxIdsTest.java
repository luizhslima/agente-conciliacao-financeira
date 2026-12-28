package dev.reconagent.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class BrazilianTaxIdsTest {

    private final Random random = new Random(7);

    @RepeatedTest(50)
    void geraDocumentosValidos() {
        assertThat(BrazilianTaxIds.isValidCpf(BrazilianTaxIds.randomCpf(random))).isTrue();
        assertThat(BrazilianTaxIds.isValidCnpj(BrazilianTaxIds.randomCnpj(random))).isTrue();
    }

    @Test
    void validaDocumentosConhecidos() {
        assertThat(BrazilianTaxIds.isValidCpf("529.982.247-25")).isTrue();
        assertThat(BrazilianTaxIds.isValidCpf("529.982.247-26")).isFalse();
        assertThat(BrazilianTaxIds.isValidCpf("111.111.111-11")).isFalse();
        assertThat(BrazilianTaxIds.isValidCnpj("11.222.333/0001-81")).isTrue();
        assertThat(BrazilianTaxIds.isValidCnpj("11.222.333/0001-80")).isFalse();
        assertThat(BrazilianTaxIds.isValidCnpj("123")).isFalse();
    }
}
