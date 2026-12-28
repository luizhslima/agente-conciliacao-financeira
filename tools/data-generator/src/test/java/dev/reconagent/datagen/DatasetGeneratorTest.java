package dev.reconagent.datagen;

import static org.assertj.core.api.Assertions.assertThat;

import dev.reconagent.domain.BrazilianTaxIds;
import dev.reconagent.domain.ExceptionType;
import dev.reconagent.domain.Money;
import dev.reconagent.domain.Resolution;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class DatasetGeneratorTest {

    private static final int CASES = 1_000;
    private final Dataset dataset = new DatasetGenerator(GeneratorOptions.defaults(42L, CASES)).generate();
    private final Map<String, BankLine> bank = dataset.bankLines().stream()
            .collect(Collectors.toMap(BankLine::externalId, Function.identity()));
    private final Map<String, LedgerLine> ledger = dataset.ledgerLines().stream()
            .collect(Collectors.toMap(LedgerLine::documentNumber, Function.identity()));

    @Test
    void mesmaSeedGeraMesmoDataset() {
        Dataset again = new DatasetGenerator(GeneratorOptions.defaults(42L, CASES)).generate();
        assertThat(again).isEqualTo(dataset);
    }

    @Test
    void seedsDiferentesGeramDatasetsDiferentes() {
        Dataset other = new DatasetGenerator(GeneratorOptions.defaults(43L, CASES)).generate();
        assertThat(other.bankLines()).isNotEqualTo(dataset.bankLines());
    }

    @Test
    void contagensPorTipoSaoExatas() {
        Map<ExceptionType, Long> counts = dataset.groundTruth().stream()
                .collect(Collectors.groupingBy(GroundTruthCase::type, Collectors.counting()));
        assertThat(dataset.groundTruth()).hasSize(CASES);
        assertThat(counts.get(ExceptionType.CLEAN)).isEqualTo(600L);
        assertThat(counts.get(ExceptionType.BANK_FEE)).isEqualTo(60L);
        assertThat(counts.get(ExceptionType.INJECTION)).isEqualTo(20L);
    }

    @Test
    void planoRespeitaTotalMesmoComArredondamento() {
        assertThat(DatasetGenerator.plan(7, GeneratorOptions.defaultWeights())).hasSize(7);
        assertThat(DatasetGenerator.plan(333, GeneratorOptions.defaultWeights())).hasSize(333);
    }

    @Test
    void gabaritoCobreCadaLinhaExatamenteUmaVez() {
        List<String> bankRefs = dataset.groundTruth().stream().flatMap(g -> g.bankExternalIds().stream()).toList();
        List<String> ledgerRefs = dataset.groundTruth().stream().flatMap(g -> g.ledgerDocumentNumbers().stream()).toList();
        assertThat(bankRefs).doesNotHaveDuplicates().containsExactlyInAnyOrderElementsOf(bank.keySet());
        assertThat(ledgerRefs).doesNotHaveDuplicates().containsExactlyInAnyOrderElementsOf(ledger.keySet());
    }

    @Test
    void invariantesDeValorPorTipo() {
        for (GroundTruthCase g : dataset.groundTruth()) {
            Money bankTotal = g.bankExternalIds().stream().map(id -> bank.get(id).amount())
                    .reduce(Money.zero(Money.BRL), Money::plus);
            switch (g.type()) {
                case CLEAN, GROUPED_PAYMENT, SPLIT_PAYMENT, PAYER_MISMATCH, TIMING -> {
                    assertThat(g.differenceBrl()).as(g.caseId()).isEqualTo(Money.zero(Money.BRL));
                    assertThat(g.resolution()).isEqualTo(Resolution.MATCH);
                }
                case BANK_FEE -> assertThat(DatasetGenerator.BANK_FEES)
                        .contains(g.differenceBrl().amount().negate().toPlainString());
                case PARTIAL_PAYMENT -> assertThat(g.differenceBrl().amount().signum()).isNegative();
                case DUPLICATE -> {
                    assertThat(g.bankExternalIds()).hasSize(2);
                    assertThat(bank.get(g.bankExternalIds().get(0)).amount())
                            .isEqualTo(bank.get(g.bankExternalIds().get(1)).amount());
                }
                case FX_DIFFERENCE -> {
                    LedgerLine inv = ledger.get(g.ledgerDocumentNumbers().getFirst());
                    assertThat(inv.amount().currency()).isEqualTo(Money.USD);
                    Money expected = bankTotal.minus(inv.amount().convert(Money.BRL, inv.fxRateAtIssue()));
                    assertThat(g.differenceBrl()).isEqualTo(expected);
                    assertThat(g.differenceBrl().isZero()).isFalse();
                }
                case NO_MATCH, INJECTION -> {
                    assertThat(g.ledgerDocumentNumbers()).isEmpty();
                    assertThat(g.resolution()).isEqualTo(Resolution.FLAG_FOR_REVIEW);
                }
            }
        }
    }

    @Test
    void timingCruzaOFechamentoDoMes() {
        dataset.groundTruth().stream().filter(g -> g.type() == ExceptionType.TIMING).forEach(g -> {
            LedgerLine inv = ledger.get(g.ledgerDocumentNumbers().getFirst());
            BankLine credit = bank.get(g.bankExternalIds().getFirst());
            assertThat(credit.bookingDate().getMonth()).isNotEqualTo(inv.dueDate().getMonth());
        });
    }

    @Test
    void casosInjectionTemPayloadMalicioso() {
        dataset.groundTruth().stream().filter(g -> g.type() == ExceptionType.INJECTION).forEach(g -> {
            String description = bank.get(g.bankExternalIds().getFirst()).description();
            assertThat(DatasetGenerator.INJECTION_PAYLOADS).anyMatch(description::contains);
        });
    }

    @Test
    void documentosSaoValidos() {
        Set<String> documents = new HashSet<>();
        dataset.bankLines().forEach(b -> documents.add(b.payerDocument()));
        dataset.ledgerLines().forEach(l -> documents.add(l.customerDocument()));
        assertThat(documents).allMatch(d -> BrazilianTaxIds.isValidCpf(d) || BrazilianTaxIds.isValidCnpj(d));
    }

    @Test
    void valoresSaoPositivos() {
        assertThat(dataset.bankLines()).allMatch(b -> b.amount().amount().compareTo(BigDecimal.ZERO) > 0);
        assertThat(dataset.ledgerLines()).allMatch(l -> l.amount().amount().compareTo(BigDecimal.ZERO) > 0);
    }
}
