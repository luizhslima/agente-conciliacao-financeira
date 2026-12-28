package dev.reconagent.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void normalizaEscalaParaIgualdadeExata() {
        assertThat(Money.brl("10")).isEqualTo(Money.brl("10.00"));
        assertThat(Money.brl("0.005").amount()).isEqualByComparingTo("0.00"); // HALF_EVEN
        assertThat(Money.brl("0.015").amount()).isEqualByComparingTo("0.02");
    }

    @Test
    void somaESubtrai() {
        assertThat(Money.brl("1000.00").minus(Money.brl("3.50"))).isEqualTo(Money.brl("996.50"));
        assertThat(Money.brl("0.10").plus(Money.brl("0.20"))).isEqualTo(Money.brl("0.30"));
    }

    @Test
    void converteMoeda() {
        Money usd = Money.of("100.00", Money.USD);
        assertThat(usd.convert(Money.BRL, new BigDecimal("5.4321"))).isEqualTo(Money.brl("543.21"));
    }

    @Test
    void recusaOperarMoedasDiferentes() {
        assertThatThrownBy(() -> Money.brl("1").plus(Money.of("1", Money.USD)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
