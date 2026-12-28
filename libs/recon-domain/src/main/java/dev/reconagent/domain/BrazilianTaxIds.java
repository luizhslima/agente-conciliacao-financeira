package dev.reconagent.domain;

import java.util.random.RandomGenerator;

/**
 * Geração e validação de CPF e CNPJ (dígitos verificadores).
 *
 * <p>Usado pelo gerador sintético e, na ingestão, para identificar documentos a mascarar.
 */
public final class BrazilianTaxIds {

    private static final int[] CPF_WEIGHTS_1 = {10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CPF_WEIGHTS_2 = {11, 10, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CNPJ_WEIGHTS_1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] CNPJ_WEIGHTS_2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private BrazilianTaxIds() {
    }

    /** Gera um CPF válido, somente dígitos (11). */
    public static String randomCpf(RandomGenerator random) {
        int[] digits = new int[11];
        do {
            for (int i = 0; i < 9; i++) {
                digits[i] = random.nextInt(10);
            }
        } while (allEqual(digits, 9));
        digits[9] = checkDigit(digits, CPF_WEIGHTS_1);
        digits[10] = checkDigit(digits, CPF_WEIGHTS_2);
        return toString(digits);
    }

    /** Gera um CNPJ válido de matriz (filial 0001), somente dígitos (14). */
    public static String randomCnpj(RandomGenerator random) {
        int[] digits = new int[14];
        for (int i = 0; i < 8; i++) {
            digits[i] = random.nextInt(10);
        }
        digits[8] = 0;
        digits[9] = 0;
        digits[10] = 0;
        digits[11] = 1;
        digits[12] = checkDigit(digits, CNPJ_WEIGHTS_1);
        digits[13] = checkDigit(digits, CNPJ_WEIGHTS_2);
        return toString(digits);
    }

    public static boolean isValidCpf(String value) {
        int[] digits = parse(value, 11);
        return digits != null
                && !allEqual(digits, 11)
                && digits[9] == checkDigit(digits, CPF_WEIGHTS_1)
                && digits[10] == checkDigit(digits, CPF_WEIGHTS_2);
    }

    public static boolean isValidCnpj(String value) {
        int[] digits = parse(value, 14);
        return digits != null
                && !allEqual(digits, 14)
                && digits[12] == checkDigit(digits, CNPJ_WEIGHTS_1)
                && digits[13] == checkDigit(digits, CNPJ_WEIGHTS_2);
    }

    private static int checkDigit(int[] digits, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) {
            sum += digits[i] * weights[i];
        }
        int rest = sum % 11;
        return rest < 2 ? 0 : 11 - rest;
    }

    private static int[] parse(String value, int length) {
        if (value == null) {
            return null;
        }
        String onlyDigits = value.replaceAll("\\D", "");
        if (onlyDigits.length() != length) {
            return null;
        }
        int[] digits = new int[length];
        for (int i = 0; i < length; i++) {
            digits[i] = onlyDigits.charAt(i) - '0';
        }
        return digits;
    }

    private static boolean allEqual(int[] digits, int length) {
        for (int i = 1; i < length; i++) {
            if (digits[i] != digits[0]) {
                return false;
            }
        }
        return true;
    }

    private static String toString(int[] digits) {
        StringBuilder sb = new StringBuilder(digits.length);
        for (int d : digits) {
            sb.append(d);
        }
        return sb.toString();
    }
}
