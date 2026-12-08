package me.dio.orcamento.service;

import me.dio.orcamento.ai.OrcamentoTools;
import me.dio.orcamento.domain.model.TipoTransacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class TransacaoServiceTest {

    @Autowired
    TransacaoService service;

    @Autowired
    OrcamentoTools tools;

    @Test
    void calculaSaldoDoMes() {
        var hoje = LocalDate.now();
        service.registrar("Salário", new BigDecimal("5000"), TipoTransacao.RECEITA, "Salário", hoje);
        service.registrar("Mercado", new BigDecimal("350.50"), TipoTransacao.DESPESA, "Alimentação", hoje);

        var saldo = service.saldoDoMes(YearMonth.now());

        assertThat(saldo.receitas()).isEqualByComparingTo("5000");
        assertThat(saldo.despesas()).isEqualByComparingTo("350.50");
        assertThat(saldo.saldo()).isEqualByComparingTo("4649.50");
    }

    @Test
    void ferramentasDaIaRegistramEConsultam() {
        tools.registrarTransacao("Uber", new BigDecimal("27.90"), TipoTransacao.DESPESA, "Transporte", null);

        assertThat(tools.gastoPorCategoria("transporte", null)).contains("27.90");
        assertThat(tools.listarTransacoes(null)).hasSize(1);
    }

    @Test
    void entendeMesEmVariosFormatos() {
        assertThat(OrcamentoTools.parseMes("2026-03")).isEqualTo(YearMonth.of(2026, 3));
        assertThat(OrcamentoTools.parseMes("2026-03-15")).isEqualTo(YearMonth.of(2026, 3));
        assertThat(OrcamentoTools.parseMes("03/2026")).isEqualTo(YearMonth.of(2026, 3));
        assertThat(OrcamentoTools.parseMes("atual")).isEqualTo(YearMonth.now());
    }

    @Test
    void rejeitaValorNaoPositivo() {
        assertThatThrownBy(() -> service.registrar("x", BigDecimal.ZERO, TipoTransacao.DESPESA, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
