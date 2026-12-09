package dio.budgeting.application.output;

import dio.budgeting.domain.Transaction;

import java.math.BigDecimal;

public record TransactionOutput(String id, String description, String category, double value) {
    public static TransactionOutput from(Transaction transaction) {
        return new TransactionOutput(
                transaction.getId().uuid().toString(),
                transaction.getDescription(),
                transaction.getCategory().name(),
                // amount fica em centavos no domínio; aqui vira reais (3000 -> 30.00)
                BigDecimal.valueOf(transaction.getAmount(), 2).doubleValue());
    }
}
