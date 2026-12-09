package dio.budgeting;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TransactionValidationTest {

    @Test
    void should_rejectTransaction_when_amountIsNotPositive() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Transaction("Padaria", 0, Category.GROCERIES))
                .withMessageContaining("maior que zero");
    }

    @Test
    void should_rejectTransaction_when_descriptionIsBlank() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Transaction("  ", 3000, Category.GROCERIES))
                .withMessageContaining("descrição");
    }

    @Test
    void should_rejectTransaction_when_categoryIsMissing() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Transaction("Padaria", 3000, null))
                .withMessageContaining("categoria");
    }

    @Test
    void should_trimDescription_when_transactionIsValid() {
        var transaction = new Transaction("  Padaria  ", 3000, Category.GROCERIES);
        assertThat(transaction.getDescription()).isEqualTo("Padaria");
    }
}
