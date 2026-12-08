# API Inteligente de Orçamento com Reconhecimento de Fala

Projeto do desafio **"Desenvolvendo sua API Inteligente com Reconhecimento de Fala e Spring Boot"**
(bootcamp Itaú - Java com Inteligência Artificial, DIO).

Uma API de orçamento financeiro que entende **comandos de voz**: transforma o áudio em texto,
usa IA (Spring AI `ChatClient` + **Tool Calling**) para acionar funções reais da aplicação
e devolve a resposta **em áudio**.

Esta versão roda **100% local e gratuita** no Mac, sem chave de API:

```
 áudio ──► Whisper local ──► ChatClient + Tools (Ollama qwen2.5:3b) ──► say (voz Luciana) ──► mp3
                                        │
                                        ▼
                            TransacaoService ──► JPA / H2
```

## Tecnologias
- Java 25, Spring Boot 4.2 (Web MVC, Data JPA, Validation), banco H2 em memória
- Spring AI 2.1: `ChatClient`, `@Tool`, `TranscriptionModel`, `TextToSpeechModel`
- Ollama + `qwen2.5:3b` (chat com Tool Calling)
- openai-whisper, modelo `small` (fala para texto)
- `say` do macOS + `ffmpeg` (texto para fala)

## Arquitetura em camadas
| Camada | Classe | Papel |
|---|---|---|
| domain | `Transacao`, `TipoTransacao`, `TransacaoRepository` | Entidade e persistência |
| service | `TransacaoService` | Regras de negócio (registrar, saldo, gasto por categoria…) |
| ai | `OrcamentoTools` | Funções `@Tool` que a IA pode chamar |
| ai | `AssistenteService` | Orquestra transcrição → chat → síntese de voz |
| ai.local | `WhisperLocalTranscriptionModel`, `MacSayTextToSpeechModel` | Implementações locais das interfaces de áudio do Spring AI |
| controller | `TransacaoController`, `AssistenteController` | Endpoints REST |

O `AssistenteService` depende só das **interfaces** do Spring AI. Para usar a OpenAI, como no
curso, troque o starter `spring-ai-starter-model-ollama` por `spring-ai-starter-model-openai`,
apague o pacote `ai.local` e configure `spring.ai.openai.*`. O resto do código não muda.

### Ferramentas disponíveis para a IA (Tool Calling)
- `registrarTransacao`: registra uma receita ou despesa
- `consultarSaldo`: receitas, despesas e saldo do mês
- `gastoPorCategoria`: total gasto em uma categoria
- `listarTransacoes`: lançamentos do mês
- `removerTransacao`: remove um lançamento pelo id

## Como rodar
Pré-requisitos (uma vez só): `brew install ollama ffmpeg`, `ollama pull qwen2.5:3b` e o
openai-whisper instalado (caminho configurável em `app.audio.whisper.executavel` ou na variável `WHISPER_BIN`).

Terminal 1:
```bash
ollama serve
```
Terminal 2:
```bash
./mvnw spring-boot:run
```

## Endpoints

### Orçamento (REST, sem IA)
```bash
curl -X POST localhost:8080/transacoes -H 'Content-Type: application/json' \
  -d '{"descricao":"Salário","valor":5000,"tipo":"RECEITA","categoria":"Salário"}'
curl localhost:8080/transacoes?mes=2026-12
curl localhost:8080/transacoes/saldo
curl -X DELETE localhost:8080/transacoes/1
```

### Assistente por texto
```bash
curl -X POST localhost:8080/assistente/texto -H 'Content-Type: application/json' \
  -d '{"comando":"Gastei 45 reais com almoço hoje"}'
```

### Assistente por voz (fluxo completo)
Grave um áudio (Gravador de Voz ou QuickTime) e envie:
```bash
curl -X POST localhost:8080/assistente/voz -F audio=@comando.m4a -o resposta.mp3 -D -
afplay resposta.mp3
```
Os cabeçalhos `X-Transcricao` e `X-Resposta` trazem o texto (URL-encoded).

Etapas separadas:
- `POST /assistente/transcrever` (multipart `audio`): áudio → texto
- `POST /assistente/falar` (`{"texto":"..."}`): texto → mp3

Tempo médio num Mac com 8 GB: ~13 a 20 s por comando de texto, ~30 s pelo fluxo de voz completo.

## Testes
```bash
./mvnw test
```
