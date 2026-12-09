package dio.budgeting.infrastructure.ai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Executa um programa instalado no Mac (whisper, say, ffmpeg) e falha com uma mensagem clara. */
final class LocalCommand {

    private LocalCommand() {
    }

    static void executar(List<String> comando, Duration timeout) {
        try {
            var processo = new ProcessBuilder(comando).redirectErrorStream(true).start();
            if (!processo.waitFor(timeout.toSeconds(), TimeUnit.SECONDS)) {
                processo.destroyForcibly();
                throw new IllegalStateException("Tempo esgotado executando " + comando.getFirst());
            }
            var saida = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (processo.exitValue() != 0) {
                throw new IllegalStateException("Falha ao executar %s: %s".formatted(comando.getFirst(), saida.strip()));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível executar " + comando.getFirst() + ". Ele está instalado?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Execução interrompida: " + comando.getFirst(), e);
        }
    }
}
