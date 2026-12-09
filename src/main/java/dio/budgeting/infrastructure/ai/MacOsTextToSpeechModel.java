package dio.budgeting.infrastructure.ai;

import org.springframework.ai.audio.tts.Speech;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.audio.tts.TextToSpeechResponse;
import org.springframework.util.FileSystemUtils;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;

/**
 * Texto para fala 100% local e gratuita: comando {@code say} do macOS (voz pt-BR)
 * e {@code ffmpeg} para converter em mp3. Implementa {@link TextToSpeechModel} do Spring AI.
 */
public class MacOsTextToSpeechModel implements TextToSpeechModel {

    private final String voz;
    private final String ffmpeg;

    public MacOsTextToSpeechModel(String voz, String ffmpeg) {
        this.voz = voz;
        this.ffmpeg = ffmpeg;
    }

    @Override
    public TextToSpeechResponse call(TextToSpeechPrompt prompt) {
        var texto = prompt.getInstructions().getText();
        java.nio.file.Path pasta = null;
        try {
            pasta = Files.createTempDirectory("say-");
            var entrada = pasta.resolve("texto.txt");
            var aiff = pasta.resolve("fala.aiff");
            var mp3 = pasta.resolve("fala.mp3");
            Files.writeString(entrada, texto);

            LocalCommand.executar(List.of("say", "-v", voz, "-f", entrada.toString(), "-o", aiff.toString()),
                    Duration.ofMinutes(2));
            LocalCommand.executar(List.of(ffmpeg, "-loglevel", "error", "-y", "-i", aiff.toString(), mp3.toString()),
                    Duration.ofMinutes(2));

            return new TextToSpeechResponse(List.of(new Speech(Files.readAllBytes(mp3))));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao sintetizar a voz", e);
        } finally {
            if (pasta != null) {
                try {
                    FileSystemUtils.deleteRecursively(pasta);
                } catch (IOException ignored) {
                    // arquivo temporário; o sistema limpa depois
                }
            }
        }
    }

    @Override
    public Flux<TextToSpeechResponse> stream(TextToSpeechPrompt prompt) {
        return Flux.just(call(prompt));
    }
}
