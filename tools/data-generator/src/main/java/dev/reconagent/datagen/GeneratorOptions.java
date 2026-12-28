package dev.reconagent.datagen;

import dev.reconagent.domain.ExceptionType;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Parâmetros da geração.
 *
 * @param weights peso relativo de cada tipo de caso; as contagens finais são exatas (maior resto)
 */
public record GeneratorOptions(long seed, int cases, YearMonth month, Path outputDir, Map<ExceptionType, Integer> weights) {

    public GeneratorOptions {
        if (cases <= 0) {
            throw new IllegalArgumentException("cases deve ser positivo");
        }
        weights = Collections.unmodifiableMap(new EnumMap<>(weights));
    }

    /** Distribuição padrão: ~60% casos limpos, o resto dividido entre as exceções do projeto. */
    public static Map<ExceptionType, Integer> defaultWeights() {
        Map<ExceptionType, Integer> w = new EnumMap<>(ExceptionType.class);
        w.put(ExceptionType.CLEAN, 60);
        w.put(ExceptionType.PARTIAL_PAYMENT, 5);
        w.put(ExceptionType.BANK_FEE, 6);
        w.put(ExceptionType.GROUPED_PAYMENT, 4);
        w.put(ExceptionType.SPLIT_PAYMENT, 4);
        w.put(ExceptionType.DUPLICATE, 3);
        w.put(ExceptionType.FX_DIFFERENCE, 3);
        w.put(ExceptionType.PAYER_MISMATCH, 5);
        w.put(ExceptionType.TIMING, 5);
        w.put(ExceptionType.NO_MATCH, 3);
        w.put(ExceptionType.INJECTION, 2);
        return w;
    }

    public static GeneratorOptions defaults(long seed, int cases) {
        return new GeneratorOptions(seed, cases, YearMonth.of(2026, 11), Path.of("build", "dataset"), defaultWeights());
    }

    /** Lê argumentos no formato {@code --chave=valor}: seed, cases, month (AAAA-MM), out. */
    public static GeneratorOptions parse(String[] args) {
        long seed = 42L;
        int cases = 500;
        YearMonth month = YearMonth.of(2026, 11);
        Path out = Path.of("build", "dataset");
        for (String arg : args) {
            String[] kv = arg.replaceFirst("^--", "").split("=", 2);
            if (kv.length != 2) {
                throw new IllegalArgumentException("Argumento inválido: " + arg + " (use --chave=valor)");
            }
            switch (kv[0]) {
                case "seed" -> seed = Long.parseLong(kv[1]);
                case "cases" -> cases = Integer.parseInt(kv[1]);
                case "month" -> month = YearMonth.parse(kv[1]);
                case "out" -> out = Path.of(kv[1]);
                default -> throw new IllegalArgumentException("Opção desconhecida: " + kv[0]);
            }
        }
        return new GeneratorOptions(seed, cases, month, out, defaultWeights());
    }
}
