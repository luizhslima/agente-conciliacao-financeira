package dev.reconagent.datagen;

import dev.reconagent.domain.Money;
import java.time.LocalDate;

/** Linha do extrato bancário (crédito recebido). */
public record BankLine(
        String externalId,
        LocalDate bookingDate,
        Money amount,
        String description,
        String payerName,
        String payerDocument) {
}
