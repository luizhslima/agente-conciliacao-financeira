package dev.reconagent.datagen;

import dev.reconagent.domain.ExceptionType;
import dev.reconagent.domain.Money;
import dev.reconagent.domain.Resolution;
import java.util.List;

/**
 * Gabarito de um caso: quais linhas do extrato e do razão pertencem juntas e qual o desfecho correto.
 *
 * @param differenceBrl total do extrato menos total do razão, em BRL; {@code null} quando não há razão
 */
public record GroundTruthCase(
        String caseId,
        ExceptionType type,
        Resolution resolution,
        List<String> bankExternalIds,
        List<String> ledgerDocumentNumbers,
        Money differenceBrl,
        String note) {

    public GroundTruthCase {
        bankExternalIds = List.copyOf(bankExternalIds);
        ledgerDocumentNumbers = List.copyOf(ledgerDocumentNumbers);
    }
}
