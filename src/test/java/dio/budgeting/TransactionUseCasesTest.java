package dio.budgeting;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SumTransactionsByCategoryUseCase;
import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("h2")
class TransactionUseCasesTest {
    @Autowired
    PersistTransactionUseCase persistTransactionUseCase;

    @Autowired
    ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;

    @Autowired
    SumTransactionsByCategoryUseCase sumTransactionsByCategoryUseCase;

    @Test
    void should_sumTransactionsByCategory_when_summaryIsRequested() {
        var before = sumTransactionsByCategoryUseCase.execute(Category.AUTO);

        persistTransactionUseCase.execute(new PersistTransactionInput("Gasolina", 15000, Category.AUTO));
        persistTransactionUseCase.execute(new PersistTransactionInput("Troca de óleo", 9990, Category.AUTO));

        var after = sumTransactionsByCategoryUseCase.execute(Category.AUTO);
        assertThat(after.count()).isEqualTo(before.count() + 2);
        assertThat(after.total()).isEqualTo(before.total() + 249.90, org.assertj.core.data.Offset.offset(0.001));
    }

    @Test
    void should_persistAndListTransaction_when_toolsAreCalled() {
        var saved = persistTransactionUseCase.execute(
                new PersistTransactionInput("Remédio para dor de cabeça", 2590, Category.PHARMA));

        assertThat(saved.id()).isNotBlank();
        assertThat(saved.value()).isEqualTo(25.90);

        var pharma = listTransactionsByCategoryUseCase.execute(Category.PHARMA);
        assertThat(pharma).extracting("description").contains("Remédio para dor de cabeça");
        assertThat(listTransactionsByCategoryUseCase.execute(Category.AUTO))
                .extracting("description").doesNotContain("Remédio para dor de cabeça");
    }
}
