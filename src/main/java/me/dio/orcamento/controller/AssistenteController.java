package me.dio.orcamento.controller;

import me.dio.orcamento.ai.AssistenteService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Endpoints da API inteligente: comandos por texto e por voz. */
@RestController
@RequestMapping("/assistente")
public class AssistenteController {

    private static final MediaType AUDIO_MPEG = MediaType.parseMediaType("audio/mpeg");

    private final AssistenteService assistente;

    public AssistenteController(AssistenteService assistente) {
        this.assistente = assistente;
    }

    /** Comando digitado -> resposta em texto (já com Tool Calling). */
    @PostMapping("/texto")
    public Map<String, String> texto(@RequestBody Map<String, String> body) {
        var comando = body.getOrDefault("comando", "");
        if (comando.isBlank()) {
            throw new IllegalArgumentException("Envie o campo 'comando'.");
        }
        return Map.of("comando", comando, "resposta", assistente.conversar(comando));
    }

    /** Apenas transcrição: áudio -> texto. */
    @PostMapping(value = "/transcrever", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> transcrever(@RequestParam("audio") MultipartFile audio) {
        return Map.of("transcricao", assistente.transcrever(audio.getResource()));
    }

    /** Apenas síntese: texto -> áudio mp3. */
    @PostMapping(value = "/falar", produces = "audio/mpeg")
    public ResponseEntity<byte[]> falar(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok().contentType(AUDIO_MPEG).body(assistente.sintetizar(body.getOrDefault("texto", "")));
    }

    /**
     * Fluxo completo por voz: envia o áudio do comando e recebe a resposta falada (mp3).
     * A transcrição e a resposta em texto vão nos cabeçalhos X-Transcricao e X-Resposta (URL-encoded).
     */
    @PostMapping(value = "/voz", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "audio/mpeg")
    public ResponseEntity<byte[]> voz(@RequestParam("audio") MultipartFile audio) {
        var r = assistente.processarComandoDeVoz(audio.getResource());
        return ResponseEntity.ok()
                .contentType(AUDIO_MPEG)
                .header("X-Transcricao", encode(r.transcricao()))
                .header("X-Resposta", encode(r.resposta()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"resposta.mp3\"")
                .body(r.audio());
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
