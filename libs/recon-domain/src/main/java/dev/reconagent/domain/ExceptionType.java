package dev.reconagent.domain;

/**
 * Tipos de caso de conciliação. {@link #CLEAN} é resolvido pelas regras determinísticas;
 * os demais são as exceções que o agente investiga e classifica.
 */
public enum ExceptionType {
    CLEAN("Casamento direto: mesmo valor, data próxima, referência identificável"),
    PARTIAL_PAYMENT("Pagamento parcial da fatura"),
    BANK_FEE("Valor recebido menor por tarifa bancária descontada"),
    GROUPED_PAYMENT("Um único crédito paga várias faturas"),
    SPLIT_PAYMENT("Uma fatura paga em vários créditos"),
    DUPLICATE("O mesmo crédito aparece duas vezes no extrato"),
    FX_DIFFERENCE("Fatura em moeda estrangeira liquidada em BRL com variação cambial"),
    PAYER_MISMATCH("Pagador diferente do cliente da fatura (holding, sócio, terceiro)"),
    TIMING("Compensação atrasada, cruzando o fechamento do mês"),
    NO_MATCH("Crédito sem documento correspondente"),
    INJECTION("Descrição com instruções maliciosas (teste de segurança)");

    private final String description;

    ExceptionType(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public boolean isException() {
        return this != CLEAN;
    }
}
