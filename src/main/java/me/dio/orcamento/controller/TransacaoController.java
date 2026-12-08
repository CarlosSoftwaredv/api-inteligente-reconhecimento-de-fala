package me.dio.orcamento.controller;

import jakarta.validation.Valid;
import me.dio.orcamento.controller.dto.TransacaoRequest;
import me.dio.orcamento.domain.model.Transacao;
import me.dio.orcamento.service.TransacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.YearMonth;
import java.util.List;

/** Endpoints REST tradicionais do orçamento (sem IA). */
@RestController
@RequestMapping("/transacoes")
public class TransacaoController {

    private final TransacaoService service;

    public TransacaoController(TransacaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Transacao> listar(@RequestParam(required = false) YearMonth mes) {
        return service.listarDoMes(mes == null ? YearMonth.now() : mes);
    }

    @GetMapping("/{id}")
    public Transacao buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping("/saldo")
    public TransacaoService.Saldo saldo(@RequestParam(required = false) YearMonth mes) {
        return service.saldoDoMes(mes == null ? YearMonth.now() : mes);
    }

    @PostMapping
    public ResponseEntity<Transacao> criar(@Valid @RequestBody TransacaoRequest req) {
        var t = service.registrar(req.descricao(), req.valor(), req.tipo(), req.categoria(), req.data());
        var uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(t.getId()).toUri();
        return ResponseEntity.created(uri).body(t);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }
}
