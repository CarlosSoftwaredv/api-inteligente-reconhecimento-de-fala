package me.dio.orcamento.service;

import me.dio.orcamento.domain.model.TipoTransacao;
import me.dio.orcamento.domain.model.Transacao;
import me.dio.orcamento.domain.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Regras de negócio do orçamento. É usada tanto pelos endpoints REST quanto pelas
 * ferramentas (Tool Calling) que a IA aciona.
 */
@Service
public class TransacaoService {

    private final TransacaoRepository repository;

    public TransacaoService(TransacaoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Transacao registrar(String descricao, BigDecimal valor, TipoTransacao tipo, String categoria, LocalDate data) {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor deve ser maior que zero.");
        }
        var categoriaNormalizada = (categoria == null || categoria.isBlank()) ? "Outros" : categoria.trim();
        var dataLancamento = data == null ? LocalDate.now() : data;
        return repository.save(new Transacao(descricao, valor, tipo, categoriaNormalizada, dataLancamento));
    }

    @Transactional(readOnly = true)
    public List<Transacao> listarDoMes(YearMonth mes) {
        return repository.findByDataBetweenOrderByDataDesc(mes.atDay(1), mes.atEndOfMonth());
    }

    @Transactional(readOnly = true)
    public Transacao buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Transação %d não encontrada.".formatted(id)));
    }

    @Transactional(readOnly = true)
    public Saldo saldoDoMes(YearMonth mes) {
        var inicio = mes.atDay(1);
        var fim = mes.atEndOfMonth();
        var receitas = repository.somarPorTipo(TipoTransacao.RECEITA, inicio, fim);
        var despesas = repository.somarPorTipo(TipoTransacao.DESPESA, inicio, fim);
        return new Saldo(mes.toString(), receitas, despesas, receitas.subtract(despesas));
    }

    @Transactional(readOnly = true)
    public BigDecimal gastoPorCategoria(String categoria, YearMonth mes) {
        return repository.findByCategoriaIgnoreCaseAndDataBetween(categoria, mes.atDay(1), mes.atEndOfMonth())
                .stream()
                .filter(t -> t.getTipo() == TipoTransacao.DESPESA)
                .map(Transacao::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void remover(Long id) {
        repository.delete(buscar(id));
    }

    public record Saldo(String mes, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo) {
    }
}
