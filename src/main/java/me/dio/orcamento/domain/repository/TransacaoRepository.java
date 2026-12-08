package me.dio.orcamento.domain.repository;

import me.dio.orcamento.domain.model.TipoTransacao;
import me.dio.orcamento.domain.model.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    List<Transacao> findByDataBetweenOrderByDataDesc(LocalDate inicio, LocalDate fim);

    List<Transacao> findByCategoriaIgnoreCaseAndDataBetween(String categoria, LocalDate inicio, LocalDate fim);

    @Query("select coalesce(sum(t.valor), 0) from tb_transacao t where t.tipo = :tipo and t.data between :inicio and :fim")
    BigDecimal somarPorTipo(TipoTransacao tipo, LocalDate inicio, LocalDate fim);
}
