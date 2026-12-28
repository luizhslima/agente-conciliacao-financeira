package dev.reconagent.datagen;

/**
 * Ponto de entrada. Exemplo:
 *
 * <pre>./gradlew :tools:data-generator:run --args="--seed=42 --cases=500 --month=2026-11 --out=build/dataset"</pre>
 */
public final class DataGeneratorCli {

    private DataGeneratorCli() {
    }

    public static void main(String[] args) {
        GeneratorOptions options = GeneratorOptions.parse(args);
        Dataset dataset = new DatasetGenerator(options).generate();
        CsvDatasetWriter.write(dataset, options);
        System.out.printf("Dataset gerado em %s: %d casos, %d linhas de extrato, %d títulos no razão (seed=%d)%n",
                options.outputDir().toAbsolutePath(), dataset.groundTruth().size(), dataset.bankLines().size(),
                dataset.ledgerLines().size(), options.seed());
    }
}
