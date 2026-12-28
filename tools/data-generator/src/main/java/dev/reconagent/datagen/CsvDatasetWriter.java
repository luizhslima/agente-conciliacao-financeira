package dev.reconagent.datagen;

import dev.reconagent.domain.ExceptionType;
import dev.reconagent.domain.Money;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Grava o dataset em CSV (RFC 4180, UTF-8, separador vírgula, ponto decimal). */
public final class CsvDatasetWriter {

    public static final String BANK_FILE = "bank_statement.csv";
    public static final String LEDGER_FILE = "ledger.csv";
    public static final String GROUND_TRUTH_FILE = "ground_truth.csv";
    public static final String MANIFEST_FILE = "manifest.properties";

    private CsvDatasetWriter() {
    }

    public static void write(Dataset dataset, GeneratorOptions options) {
        Path dir = options.outputDir();
        try {
            Files.createDirectories(dir);
            writeCsv(dir.resolve(BANK_FILE),
                    List.of("external_id", "booking_date", "amount", "currency", "description", "payer_name", "payer_document"),
                    dataset.bankLines(), b -> List.of(b.externalId(), b.bookingDate().toString(), amount(b.amount()),
                            currency(b.amount()), b.description(), b.payerName(), b.payerDocument()));
            writeCsv(dir.resolve(LEDGER_FILE),
                    List.of("document_number", "customer_name", "customer_document", "issue_date", "due_date", "amount", "currency",
                            "fx_rate_at_issue"),
                    dataset.ledgerLines(), l -> List.of(l.documentNumber(), l.customerName(), l.customerDocument(),
                            l.issueDate().toString(), l.dueDate().toString(), amount(l.amount()), currency(l.amount()),
                            l.fxRateAtIssue() == null ? "" : l.fxRateAtIssue().toPlainString()));
            writeCsv(dir.resolve(GROUND_TRUTH_FILE),
                    List.of("case_id", "exception_type", "resolution", "bank_external_ids", "ledger_document_numbers",
                            "difference_brl", "note"),
                    dataset.groundTruth(), g -> List.of(g.caseId(), g.type().name(), g.resolution().name(),
                            String.join("|", g.bankExternalIds()), String.join("|", g.ledgerDocumentNumbers()),
                            g.differenceBrl() == null ? "" : amount(g.differenceBrl()), g.note()));
            writeManifest(dir.resolve(MANIFEST_FILE), dataset, options);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static <T> void writeCsv(Path file, List<String> header, List<T> rows, Function<T, List<String>> mapper)
            throws IOException {
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write(String.join(",", header));
            w.write("\n");
            for (T row : rows) {
                w.write(mapper.apply(row).stream().map(CsvDatasetWriter::escape).collect(Collectors.joining(",")));
                w.write("\n");
            }
        }
    }

    private static void writeManifest(Path file, Dataset dataset, GeneratorOptions options) throws IOException {
        Map<ExceptionType, Long> counts = dataset.groundTruth().stream()
                .collect(Collectors.groupingBy(GroundTruthCase::type, () -> new TreeMap<>(), Collectors.counting()));
        StringBuilder sb = new StringBuilder()
                .append("# Gerado por tools/data-generator. Não edite à mão.\n")
                .append("seed=").append(options.seed()).append('\n')
                .append("cases=").append(options.cases()).append('\n')
                .append("month=").append(options.month()).append('\n')
                .append("bank_lines=").append(dataset.bankLines().size()).append('\n')
                .append("ledger_lines=").append(dataset.ledgerLines().size()).append('\n');
        counts.forEach((type, count) -> sb.append("cases.").append(type.name()).append('=').append(count).append('\n'));
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String amount(Money money) {
        return money.amount().toPlainString();
    }

    private static String currency(Money money) {
        return money.currency().getCurrencyCode();
    }
}
