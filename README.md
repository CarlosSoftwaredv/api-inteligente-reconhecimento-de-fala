# API Inteligente de Orçamento com Reconhecimento de Fala (Spring Boot + Spring AI)

Projeto do desafio **"Desenvolvendo sua API Inteligente com Reconhecimento de Fala e Spring Boot"**, do Bootcamp **Itaú - Java com Inteligência Artificial** (DIO).

A API recebe um comando de voz ("gastei trinta reais na padaria hoje"), transcreve o áudio, deixa a IA escolher qual caso de uso executar (**Tool Calling**), grava a transação no banco e devolve a resposta **em áudio (mp3)**.

Segue a mesma estrutura do projeto da aula (`dio.budgeting`, Gradle, Lombok, MySQL via Docker Compose, camadas domain / application / infrastructure). A diferença é a IA: aqui tudo roda **local e de graça**, sem chave da OpenAI.

| Etapa | Na aula (OpenAI) | Neste projeto (gratuito) |
|---|---|---|
| Fala → texto | `whisper-1` | Whisper local (`openai-whisper`) |
| Chat + Tool Calling | `gpt-4o-mini` | Ollama (`qwen2.5:3b`) |
| Texto → fala | `gpt-4o-mini-tts` | `say` do macOS (voz Luciana) + ffmpeg |

Como o código usa as interfaces do Spring AI (`ChatClient`, `TranscriptionModel`, `TextToSpeechModel`), voltar para a OpenAI é só trocar a dependência e as propriedades. Os casos de uso não mudam.

## Fluxo

1. O cliente envia um arquivo de áudio para `POST /transactions/ai`.
2. O `TranscriptionModel` transcreve o áudio.
3. O `ChatClient` escolhe a ferramenta (`@Tool`) certa.
4. O caso de uso grava ou consulta as transações.
5. O `TextToSpeechModel` transforma a resposta em mp3.

## Estrutura

```
src/main/java/dio/budgeting
├── domain                      # Transaction, TransactionId, Category, TransactionRepository
├── application                 # casos de uso, usados pelo REST e pela IA (@Tool)
│   ├── PersistTransactionUseCase          -> tool "persist-transaction"
│   ├── ListTransactionsByCategoryUseCase  -> tool "list-transactions-by-category"
│   ├── input / output
└── infrastructure
    ├── http                    # TransactionController, request/response, tratamento de erros
    ├── persistence             # TransactionEntity + adaptador JPA do repositório
    └── ai                      # modelos de áudio locais (Whisper e say)
```

- Categorias: `GROCERIES`, `PHARMA`, `AUTO`
- Valores ficam guardados em **centavos** (`3000` = R$ 30,00)
- Prompt de sistema: `src/main/resources/prompts/system-message.st`

## Endpoints

| Método | Rota | O que faz |
|---|---|---|
| POST | `/transactions` | Cria uma transação (JSON) |
| GET | `/transactions/{category}` | Lista as transações de uma categoria |
| POST | `/transactions/ai` | Comando de voz (multipart `file`) → resposta em mp3 |

```bash
curl -X POST localhost:8080/transactions -H 'Content-Type: application/json' \
  -d '{"description":"Gasolina","category":"AUTO","amount":15000}'

curl localhost:8080/transactions/GROCERIES

curl -F file=@comando.m4a localhost:8080/transactions/ai -o resposta.mp3
```

O arquivo [`exemplo-resposta.mp3`](exemplo-resposta.mp3) é uma resposta real da API para o comando "Gastei trinta reais na padaria hoje".

## Como rodar (macOS)

Pré-requisitos: Java 25+, Docker, [Ollama](https://ollama.com), ffmpeg e Whisper.

```bash
brew install ollama ffmpeg
ollama pull qwen2.5:3b
pip install -U openai-whisper
```

```bash
ollama serve            # em outro terminal
./gradlew bootRun       # sobe o MySQL pelo compose.yml automaticamente
./gradlew test
```

Sem Docker, rode com banco H2 em memória:

```bash
./gradlew bootRun --args='--spring.profiles.active=h2'
```

O teste `OllamaToolCallingIT` (o mesmo `ToolCallingIT` da aula, com Ollama) roda com `OLLAMA_IT=true ./gradlew test`.

## Tecnologias

Java 25 · Spring Boot 4.2 · Spring AI 2.1 · Spring Data JPA · MySQL 9.6 · Docker Compose · Lombok · Gradle · Ollama · Whisper

## Referências

- Projeto da aula: [thpoiani/dio-spring-boot-learning-track (05-spring-ai)](https://github.com/thpoiani/dio-spring-boot-learning-track/tree/main/05-spring-ai)
- [Spring AI: ChatClient](https://docs.spring.io/spring-ai/reference/api/chatclient.html) · [Tools](https://docs.spring.io/spring-ai/reference/api/tools.html) · [Transcrição](https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html) · [Fala](https://docs.spring.io/spring-ai/reference/api/audio/speech.html)
