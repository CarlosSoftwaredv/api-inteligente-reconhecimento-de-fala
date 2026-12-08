package me.dio.orcamento.ai;

import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Orquestra o fluxo de voz:
 * áudio -> transcrição (fala para texto) -> ChatClient com Tool Calling -> síntese de voz (texto para fala).
 */
@Service
public class AssistenteService {

    private static final String SYSTEM_PROMPT = """
            Você é um assistente financeiro de orçamento pessoal, em português do Brasil.
            Use SEMPRE as ferramentas disponíveis para registrar, consultar, listar ou remover lançamentos;
            nunca invente valores. A data de hoje é {hoje}.
            Responda de forma curta e natural, pois a resposta pode ser convertida em áudio:
            sem markdown, sem listas longas, valores no formato "R$ 10,50".
            """;

    private final ChatClient chatClient;
    private final TranscriptionModel transcriptionModel;
    private final TextToSpeechModel textToSpeechModel;

    public AssistenteService(ChatClient.Builder chatClientBuilder,
                             OrcamentoTools tools,
                             TranscriptionModel transcriptionModel,
                             TextToSpeechModel textToSpeechModel) {
        this.chatClient = chatClientBuilder
                .defaultTools(tools)
                .build();
        this.transcriptionModel = transcriptionModel;
        this.textToSpeechModel = textToSpeechModel;
    }

    /** Interpreta um comando em texto e aciona as funções da aplicação quando necessário. */
    public String conversar(String comando) {
        return chatClient.prompt()
                .system(s -> s.text(SYSTEM_PROMPT).param("hoje", LocalDate.now().toString()))
                .user(comando)
                .call()
                .content();
    }

    /** Fala para texto (Speech-to-Text). */
    public String transcrever(Resource audio) {
        return transcriptionModel.transcribe(audio);
    }

    /** Texto para fala (Text-to-Speech). Retorna o áudio (mp3 por padrão). */
    public byte[] sintetizar(String texto) {
        return textToSpeechModel.call(texto);
    }

    /** Fluxo completo: recebe o áudio do comando e devolve transcrição, resposta e áudio da resposta. */
    public RespostaVoz processarComandoDeVoz(Resource audio) {
        var transcricao = transcrever(audio);
        var resposta = conversar(transcricao);
        return new RespostaVoz(transcricao, resposta, sintetizar(resposta));
    }

    public record RespostaVoz(String transcricao, String resposta, byte[] audio) {
    }
}
