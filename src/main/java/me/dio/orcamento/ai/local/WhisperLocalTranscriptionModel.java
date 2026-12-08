package me.dio.orcamento.ai.local;

import org.springframework.ai.audio.transcription.AudioTranscription;
import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;

/**
 * Fala para texto 100% local e gratuita, usando o Whisper (openai-whisper) instalado no Mac.
 * Implementa a interface {@link TranscriptionModel} do Spring AI, então o resto da aplicação
 * não sabe (nem precisa saber) que não é a API da OpenAI.
 */
public class WhisperLocalTranscriptionModel implements TranscriptionModel {

    private final String executavel;
    private final String modelo;
    private final String idioma;

    public WhisperLocalTranscriptionModel(String executavel, String modelo, String idioma) {
        this.executavel = executavel;
        this.modelo = modelo;
        this.idioma = idioma;
    }

    @Override
    public AudioTranscriptionResponse call(AudioTranscriptionPrompt prompt) {
        var audioRecurso = prompt.getInstructions();
        java.nio.file.Path pasta = null;
        try {
            pasta = Files.createTempDirectory("whisper-");
            var nome = audioRecurso.getFilename() == null ? "audio.m4a" : audioRecurso.getFilename();
            var extensao = nome.contains(".") ? nome.substring(nome.lastIndexOf('.')) : ".m4a";
            var audio = pasta.resolve("audio" + extensao);
            try (var in = audioRecurso.getInputStream()) {
                Files.copy(in, audio, StandardCopyOption.REPLACE_EXISTING);
            }

            ComandoLocal.executar(List.of(executavel, audio.toString(),
                    "--model", modelo,
                    "--language", idioma,
                    "--output_format", "txt",
                    "--output_dir", pasta.toString(),
                    "--fp16", "False",
                    "--verbose", "False"), Duration.ofMinutes(5));

            var texto = Files.readString(pasta.resolve("audio.txt")).strip();
            return new AudioTranscriptionResponse(new AudioTranscription(texto));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao transcrever o áudio", e);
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
}
