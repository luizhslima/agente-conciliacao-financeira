package dev.reconagent.datagen;

import dev.reconagent.domain.Money;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Título a receber no razão/ERP.
 *
 * @param fxRateAtIssue taxa BRL por unidade da moeda na emissão; {@code null} para faturas em BRL
 */
public record LedgerLine(
        String documentNumber,
        String customerName,
        String customerDocument,
        LocalDate issueDate,
        LocalDate dueDate,
        Money amount,
        BigDecimal fxRateAtIssue) {
}
