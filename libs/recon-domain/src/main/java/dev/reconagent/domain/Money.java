package dev.reconagent.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Valor monetário com moeda. Sempre normalizado para a escala da moeda (2 casas para BRL/USD).
 *
 * <p>Nunca use {@code double} para dinheiro: os testes de conciliação dependem de igualdade exata.
 */
public record Money(BigDecimal amount, Currency currency) implements Comparable<Money> {

    public static final Currency BRL = Currency.getInstance("BRL");
    public static final Currency USD = Currency.getInstance("USD");

    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.HALF_EVEN);
    }

    public static Money of(String amount, Currency currency) {
        return new Money(new BigDecimal(amount), currency);
    }

    public static Money brl(String amount) {
        return of(amount, BRL);
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    /** Multiplica pelo fator e arredonda na escala da moeda (ex.: conversão cambial, percentuais). */
    public Money times(BigDecimal factor) {
        return new Money(amount.multiply(factor), currency);
    }

    /** Converte para outra moeda pela taxa informada (1 unidade desta moeda = {@code rate} da outra). */
    public Money convert(Currency target, BigDecimal rate) {
        return new Money(amount.multiply(rate), target);
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    @Override
    public int compareTo(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Moedas diferentes: %s e %s".formatted(currency, other.currency));
        }
    }

    @Override
    public String toString() {
        return currency.getCurrencyCode() + " " + amount.toPlainString();
    }
}
