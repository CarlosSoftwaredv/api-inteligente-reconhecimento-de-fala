package dio.budgeting.application;

import dio.budgeting.application.output.SpendingSummaryOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

/** Melhoria: nova consulta financeira, também exposta para a IA como ferramenta. */
@Service
public class SumTransactionsByCategoryUseCase {
    private final TransactionRepository transactionRepository;

    public SumTransactionsByCategoryUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Tool(name = "sum-transactions-by-category",
            description = "Calcula o total gasto (em reais) e a quantidade de transações de uma categoria")
    public SpendingSummaryOutput execute(@ToolParam(description = "Categoria de uma transação") Category category) {
        return SpendingSummaryOutput.from(category, transactionRepository.findAllByCategory(category));
    }
}
