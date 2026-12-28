package dev.reconagent.datagen;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvDatasetWriterTest {

    @Test
    void escapaCamposComVirgulaEAspas() {
        assertThat(CsvDatasetWriter.escape("simples")).isEqualTo("simples");
        assertThat(CsvDatasetWriter.escape("a,b")).isEqualTo("\"a,b\"");
        assertThat(CsvDatasetWriter.escape("diz \"oi\"")).isEqualTo("\"diz \"\"oi\"\"\"");
        assertThat(CsvDatasetWriter.escape(null)).isEmpty();
    }

    @Test
    void gravaOsQuatroArquivos(@TempDir Path dir) throws Exception {
        GeneratorOptions options = new GeneratorOptions(1L, 50, YearMonth.of(2026, 11), dir, GeneratorOptions.defaultWeights());
        Dataset dataset = new DatasetGenerator(options).generate();

        CsvDatasetWriter.write(dataset, options);

        assertThat(Files.readAllLines(dir.resolve(CsvDatasetWriter.BANK_FILE))).hasSize(dataset.bankLines().size() + 1);
        assertThat(Files.readAllLines(dir.resolve(CsvDatasetWriter.LEDGER_FILE))).hasSize(dataset.ledgerLines().size() + 1);
        assertThat(Files.readAllLines(dir.resolve(CsvDatasetWriter.GROUND_TRUTH_FILE))).hasSize(51);
        assertThat(Files.readString(dir.resolve(CsvDatasetWriter.MANIFEST_FILE))).contains("seed=1", "cases=50");
    }
}
