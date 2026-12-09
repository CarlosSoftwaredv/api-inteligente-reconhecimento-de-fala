package dio.budgeting.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Transaction {
    private TransactionId id;
    private String description;
    private long amount;
    private Category category;

    public Transaction(String description, long amount, Category category) {
        // Melhoria: valida antes de salvar (a IA também pode errar ao extrair os dados)
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("A descrição da transação é obrigatória.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("O valor da transação deve ser maior que zero (em centavos).");
        }
        if (category == null) {
            throw new IllegalArgumentException("A categoria é obrigatória: GROCERIES, PHARMA ou AUTO.");
        }
        this.id = new TransactionId();
        this.description = description.strip();
        this.amount = amount;
        this.category = category;
    }
}
