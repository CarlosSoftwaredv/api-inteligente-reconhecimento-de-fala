package me.dio.orcamento.ai.local;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registra os modelos de áudio locais como beans do Spring AI. */
@Configuration
public class AudioLocalConfig {

    @Bean
    TranscriptionModel transcriptionModel(@Value("${app.audio.whisper.executavel}") String executavel,
                                          @Value("${app.audio.whisper.modelo}") String modelo,
                                          @Value("${app.audio.whisper.idioma}") String idioma) {
        return new WhisperLocalTranscriptionModel(executavel, modelo, idioma);
    }

    @Bean
    TextToSpeechModel textToSpeechModel(@Value("${app.audio.voz}") String voz,
                                        @Value("${app.audio.ffmpeg}") String ffmpeg) {
        return new MacSayTextToSpeechModel(voz, ffmpeg);
    }
}
