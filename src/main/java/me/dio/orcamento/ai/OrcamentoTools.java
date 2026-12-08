package me.dio.orcamento.ai;

import me.dio.orcamento.domain.model.TipoTransacao;
import me.dio.orcamento.service.TransacaoService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Funções reais da aplicação expostas para a IA via Tool Calling.
 * O modelo decide qual chamar a partir do comando (falado ou digitado).
 */
@Component
public class OrcamentoTools {

    private final TransacaoService service;

    public OrcamentoTools(TransacaoService service) {
        this.service = service;
    }

    @Tool(description = "Registra uma nova receita ou despesa no orçamento do usuário")
    public String registrarTransacao(
            @ToolParam(description = "Descrição curta do lançamento, ex.: 'Almoço', 'Salário'") String descricao,
            @ToolParam(description = "Valor positivo em reais") BigDecimal valor,
            @ToolParam(description = "RECEITA para entradas de dinheiro ou DESPESA para gastos") TipoTransacao tipo,
            @ToolParam(description = "Categoria, ex.: Alimentação, Transporte, Moradia, Lazer, Salário", required = false) String categoria,
            @ToolParam(description = "Data no formato AAAA-MM-DD; omita para hoje", required = false) LocalDate data) {
        var t = service.registrar(descricao, valor, tipo, categoria, data);
        return "Registrado (id %d): %s de R$ %s em %s, categoria %s."
                .formatted(t.getId(), t.getTipo(), t.getValor(), t.getData(), t.getCategoria());
    }

    @Tool(description = "Consulta o total de receitas, despesas e o saldo de um mês")
    public TransacaoService.Saldo consultarSaldo(
            @ToolParam(description = "Mês no formato AAAA-MM; omita para o mês atual", required = false) String mes) {
        return service.saldoDoMes(parseMes(mes));
    }

    @Tool(description = "Informa quanto foi gasto em uma categoria específica em um mês")
    public String gastoPorCategoria(
            @ToolParam(description = "Nome da categoria, ex.: Alimentação") String categoria,
            @ToolParam(description = "Mês no formato AAAA-MM; omita para o mês atual", required = false) String mes) {
        var ym = parseMes(mes);
        return "Gasto em %s em %s: R$ %s".formatted(categoria, ym, service.gastoPorCategoria(categoria, ym));
    }

    @Tool(description = "Lista os lançamentos (receitas e despesas) de um mês")
    public List<String> listarTransacoes(
            @ToolParam(description = "Mês no formato AAAA-MM; omita para o mês atual", required = false) String mes) {
        return service.listarDoMes(parseMes(mes)).stream()
                .map(t -> "#%d %s | %s | R$ %s | %s | %s".formatted(
                        t.getId(), t.getData(), t.getTipo(), t.getValor(), t.getCategoria(), t.getDescricao()))
                .toList();
    }

    @Tool(description = "Remove um lançamento pelo id")
    public String removerTransacao(@ToolParam(description = "Id do lançamento") Long id) {
        service.remover(id);
        return "Lançamento %d removido.".formatted(id);
    }

    /**
     * Modelos pequenos às vezes mandam o mês como "2026-12-07", "12/2026" ou "atual".
     * Aceita esses formatos e, se não entender, usa o mês atual em vez de falhar.
     */
    public static YearMonth parseMes(String mes) {
        if (mes == null || mes.isBlank()) {
            return YearMonth.now();
        }
        var m = java.util.regex.Pattern.compile("(\\d{4})-(\\d{1,2})").matcher(mes);
        if (m.find()) {
            return YearMonth.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
        }
        m = java.util.regex.Pattern.compile("(\\d{1,2})/(\\d{4})").matcher(mes);
        if (m.find()) {
            return YearMonth.of(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
        }
        return YearMonth.now();
    }
}
