# API Inteligente de Reconhecimento de Fala com Spring Boot e Spring AI

Projeto do desafio **"Desenvolvendo sua API Inteligente com Reconhecimento de Fala e Spring Boot"**, do Bootcamp **Itaú - Java com Inteligência Artificial** (DIO). Ele usa como base o [projeto final do expert Poiani](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/blob/main/05-spring-ai/README.md).

## O que o projeto faz

É uma API de transações financeiras que entende comandos de voz. O fluxo principal:

1. Recebe um arquivo de áudio enviado pelo cliente.
2. Transforma o áudio em texto (`TranscriptionModel`).
3. Usa IA para entender a intenção do comando (`ChatClient`).
4. Executa uma função real da aplicação (**Tool Calling** com `@Tool`).
5. Cria ou consulta transações no banco (MySQL + Spring Data JPA).
6. Gera a resposta final em áudio (`TextToSpeechModel`, mp3).

Exemplo: o comando "Gastei trinta reais na padaria hoje" cria uma transação GROCERIES de R$ 30,00, e a resposta vem falada. O arquivo [`exemplo-resposta.mp3`](exemplo-resposta.mp3) é uma resposta real da API.

## Melhorias que implementei

1. **IA 100% local e gratuita.** A aula usa a OpenAI. Aqui o projeto roda sem chave e sem custo:

   | Etapa | Na aula (OpenAI) | Neste projeto |
   |---|---|---|
   | Fala → texto | `whisper-1` | Whisper local (`openai-whisper`) |
   | Chat + Tool Calling | `gpt-4o-mini` | Ollama (`qwen2.5:3b`) |
   | Texto → fala | `gpt-4o-mini-tts` | `say` do macOS (voz Luciana) + ffmpeg |

   Os adaptadores ficam em `infrastructure/ai` e implementam as interfaces do Spring AI. Para voltar para a OpenAI, basta trocar a dependência e as propriedades. Os casos de uso não mudam.

2. **Nova consulta financeira e nova ferramenta para a IA.** O caso de uso `SumTransactionsByCategoryUseCase` (tool `sum-transactions-by-category`) calcula o total gasto e a quantidade de transações de uma categoria. Ele está disponível por voz ("Quanto eu gastei no mercado?") e por REST (`GET /transactions/{category}/summary`).

3. **Validações antes de salvar.** A entidade `Transaction` recusa descrição vazia, valor menor ou igual a zero e categoria ausente. Pelo REST, o erro volta como `422` com uma mensagem clara. Pela IA, o modelo recebe o erro e explica o problema em vez de gravar dados errados.

4. **Respostas da IA melhores.** O prompt de sistema (`prompts/system-message.st`) explica as categorias, pede o valor em centavos ("30 reais = 3000") e pede respostas curtas e naturais em português.

5. **Ajustes para modelos locais.**
   - A ferramenta `persist-transaction` recebe os campos direto (descrição, valor, categoria), porque modelos pequenos erram quando os campos vêm dentro de um objeto.
   - O valor de saída agora é convertido para reais (3000 → 30.00).

6. **Testes e perfil sem Docker.** Criei testes para validação, casos de uso e Tool Calling, e um perfil `h2` para rodar sem MySQL.

## Estrutura

A arquitetura em camadas é a mesma da aula:

```
src/main/java/dio/budgeting
├── domain           # Transaction (com validações), TransactionId, Category, TransactionRepository
├── application      # casos de uso usados pelo REST e pela IA (@Tool)
│   ├── PersistTransactionUseCase          -> tool "persist-transaction"
│   ├── ListTransactionsByCategoryUseCase  -> tool "list-transactions-by-category"
│   ├── SumTransactionsByCategoryUseCase   -> tool "sum-transactions-by-category"  (novo)
│   └── input / output
└── infrastructure
    ├── http         # TransactionController, request/response, tratamento de erros
    ├── persistence  # TransactionEntity + adaptador JPA
    └── ai           # Whisper e say locais (implementam as interfaces do Spring AI)
```

- Categorias: `GROCERIES`, `PHARMA`, `AUTO`
- Valores guardados em centavos

## Tecnologias

Java 25 · Spring Boot 4.2 · Spring AI 2.1 (ChatClient, Tool Calling, Transcription, Text-to-Speech) · Spring Data JPA · MySQL 9.6 · Docker Compose · Lombok · Gradle · JUnit · Ollama · Whisper

## Como executar (macOS)

Pré-requisitos: Java 25+, Docker, [Ollama](https://ollama.com), ffmpeg e Whisper.

```bash
brew install ollama ffmpeg
ollama pull qwen2.5:3b
pip install -U openai-whisper
```

```bash
ollama serve            # em outro terminal
./gradlew bootRun       # sobe o MySQL pelo compose.yml automaticamente
```

Sem Docker, rode com banco H2 em memória:

```bash
./gradlew bootRun --args='--spring.profiles.active=h2'
```

## Como testar o fluxo principal

| Método | Rota | O que faz |
|---|---|---|
| POST | `/transactions` | Cria uma transação (JSON) |
| GET | `/transactions/{category}` | Lista as transações de uma categoria |
| GET | `/transactions/{category}/summary` | Total gasto e quantidade (novo) |
| POST | `/transactions/ai` | Comando de voz (multipart `file`) → resposta em mp3 |

**1. Comando de voz.** Grave um áudio ou gere um com o `say` e envie:

```bash
say -v Luciana -o comando.aiff "Gastei trinta reais na padaria hoje"
ffmpeg -i comando.aiff comando.m4a
curl -F file=@comando.m4a localhost:8080/transactions/ai -o resposta.mp3 && afplay resposta.mp3
```

**2. Consulta por voz** com a nova ferramenta:

```bash
say -v Luciana -o pergunta.aiff "Quanto eu gastei no mercado?"
ffmpeg -i pergunta.aiff pergunta.m4a
curl -F file=@pergunta.m4a localhost:8080/transactions/ai -o resposta.mp3 && afplay resposta.mp3
```

**3. REST:**

```bash
curl -X POST localhost:8080/transactions -H 'Content-Type: application/json' \
  -d '{"description":"Gasolina","category":"AUTO","amount":15000}'

curl localhost:8080/transactions/GROCERIES
curl localhost:8080/transactions/GROCERIES/summary
# {"category":"GROCERIES","count":1,"total":30.0}

# validação: valor zero é recusado
curl -X POST localhost:8080/transactions -H 'Content-Type: application/json' \
  -d '{"description":"Teste","category":"AUTO","amount":0}'
# {"status":422,"detail":"O valor da transação deve ser maior que zero (em centavos)."}
```

**4. Testes automatizados:**

```bash
./gradlew test                     # validação, casos de uso e contexto
OLLAMA_IT=true ./gradlew test      # inclui o teste de Tool Calling com o Ollama
```

## O que aprendi

- Como o **Spring AI** separa a aplicação do provedor de IA. Com `ChatClient`, `TranscriptionModel` e `TextToSpeechModel`, troquei a OpenAI por modelos locais sem mexer na regra de negócio.
- Como o **Tool Calling** liga a IA a funções reais. O modelo só escolhe a ferramenta e os parâmetros, e quem grava e calcula é o caso de uso.
- Por que manter **casos de uso** separados. O mesmo código atende o REST e a IA, e as validações do domínio protegem o banco mesmo quando a IA erra.
- Que modelos locais pequenos precisam de um prompt mais explícito e de ferramentas mais simples (parâmetros diretos) para acertar.
- Como usar **Docker Compose** no Spring Boot para subir o MySQL junto com a aplicação.

## Referências

- [Trilha Spring Boot da DIO](https://github.com/digitalinnovationone/dio-spring-boot-learning-track) · [Projeto final 05-spring-ai](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/blob/main/05-spring-ai/README.md)
- [Spring AI: ChatClient](https://docs.spring.io/spring-ai/reference/api/chatclient.html) · [Tools](https://docs.spring.io/spring-ai/reference/api/tools.html) · [Transcrição](https://docs.spring.io/spring-ai/reference/api/audio/transcriptions.html) · [Fala](https://docs.spring.io/spring-ai/reference/api/audio/speech.html)
