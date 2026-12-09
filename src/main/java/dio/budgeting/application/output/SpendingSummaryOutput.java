package dio.budgeting.application.output;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;

import java.math.BigDecimal;
import java.util.List;

public record SpendingSummaryOutput(String category, int count, double total) {
    public static SpendingSummaryOutput from(Category category, List<Transaction> transactions) {
        long cents = transactions.stream().mapToLong(Transaction::getAmount).sum();
        return new SpendingSummaryOutput(category.name(), transactions.size(), BigDecimal.valueOf(cents, 2).doubleValue());
    }
}
