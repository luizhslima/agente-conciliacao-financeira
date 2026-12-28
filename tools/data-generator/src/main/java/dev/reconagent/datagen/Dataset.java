package dev.reconagent.datagen;

import java.util.List;

/** Resultado completo de uma geração: as duas fontes e o gabarito. */
public record Dataset(List<BankLine> bankLines, List<LedgerLine> ledgerLines, List<GroundTruthCase> groundTruth) {

    public Dataset {
        bankLines = List.copyOf(bankLines);
        ledgerLines = List.copyOf(ledgerLines);
        groundTruth = List.copyOf(groundTruth);
    }
}
