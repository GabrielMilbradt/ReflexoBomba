# 💣⭐ Reflexo Bomba

Jogo Android (Java + XML) desenvolvido como Trabalho Final de **Desenvolvimento de Aplicações Mobile**.
Integra SharedPreferences, AlertDialog, RecyclerView e consumo de WebService com JSON.

- **Autor:** _(coloque seu nome aqui)_
- **Tecnologias:** Android Studio, Java, layouts XML (sem Kotlin, Compose ou engines de jogo)
- **minSdk:** 24 • **targetSdk:** 34

## Como jogar

Estrelas ⭐ e bombas 💣 aparecem em posições aleatórias da tela e desaparecem rapidamente.

| Ação | Efeito |
|------|--------|
| Tocar numa estrela ⭐ | **+10 pontos** (+5 de bônus se tocar nos primeiros 40% do tempo de vida dela) |
| Tocar numa bomba 💣 | **-15 pontos** (nunca abaixo de 0) e **perde 1 vida** |
| Estrela que some sozinha | Nada acontece (só perde a oportunidade) |

**Fim da partida:** acontece quando o tempo de **30 segundos** acaba **ou** quando as **3 vidas** acabam.

**Dificuldade progressiva:** quanto maior a pontuação, mais rápido surgem os alvos, menos tempo eles ficam na tela e maior a chance de aparecerem bombas.

**Feedback visual:** alvos surgem/estouram com animação, pontos flutuantes (+10, +15 ⚡, -15 💥), flash dourado/vermelho na área de jogo, pontuação "pulsa", contador de tempo fica vermelho nos últimos 5 s e as vidas viram 🖤 ao serem perdidas.

## Telas

1. **Tela inicial** (`MainActivity`): nome do jogo, recorde do jogador, campo de apelido, botões *Nova Partida* e *Histórico de Jogadas*.
2. **Jogo** (`GameActivity`): pontuação em tempo real, tempo, vidas, botão *Desistir* (com AlertDialog de confirmação; a partida desistida não é registrada). Pausa automaticamente se o app for para segundo plano.
3. **Histórico de Jogadas** (`HistoricoActivity`): `RecyclerView` com as **10 partidas mais recentes** e o **Top 10 melhores pontuações**, alimentado pelo WebService. As **3 maiores pontuações** exibidas recebem destaque (🥇🥈🥉 e cores ouro/prata/bronze). Mostra mensagem quando não há registros ou quando a consulta falha.

## Requisitos do trabalho × onde estão

| Requisito | Implementação |
|-----------|---------------|
| SharedPreferences (recorde persistente) | `RecordeManager.java` – salva/atualiza o recorde; exibido em `MainActivity.onResume()` |
| AlertDialog de fim de partida | `GameActivity.mostrarFimDeJogo()` – pontuação final, *Jogar novamente* / *Tela inicial* |
| AlertDialog de desistência (opcional) | `GameActivity.confirmarDesistencia()` |
| POST ao finalizar partida | `ApiClient.registrarPartida()` |
| GET para consultar partidas | `ApiClient.consultarPartidas()` |
| RecyclerView | `HistoricoActivity` + `JogadaAdapter` + `item_jogada.xml` |
| Funciona sem WebService | O recorde local é salvo **antes** do POST; falha de rede só gera um aviso (Toast) |
| Sem dados simulados | Nenhum dado fixo no código: o histórico vem 100% das respostas do servidor |

## Integração com o WebService

Base: `https://ferdinandizdoom.com/trabalho_final/api/jogadas.php`
O campo opcional **`grupo`** é usado para filtrar só as partidas deste jogo: `"reflexo-bomba"` (constante `ApiClient.GRUPO`).

Toda a comunicação usa `HttpURLConnection` em **thread de fundo** (`ExecutorService`), com retorno na thread principal. JSON tratado com `org.json`.

### POST – registrar partida (ao fim de cada partida)

```
POST /trabalho_final/api/jogadas.php
Content-Type: application/json; charset=UTF-8

{
  "jogador": "Ana",
  "grupo": "reflexo-bomba",
  "data": "2026-12-01",
  "pontuacao": 135,
  "duracao": 30,
  "novo_recorde": true
}
```

- `duracao` = segundos efetivamente jogados.
- `novo_recorde` indica se a pontuação superou o recorde local (requisito do trabalho). Caso o servidor recuse esse campo extra, o app reenvia automaticamente apenas com os campos básicos.

### GET – consultar partidas (histórico)

```
GET /trabalho_final/api/jogadas.php?grupo=reflexo-bomba&limite=10     (10 mais recentes)
GET /trabalho_final/api/jogadas.php?grupo=reflexo-bomba&limite=1000   (base para o Top 10)
```

Resposta:

```
{
  "sucesso": true,
  "jogadas": [
    {"id": 7, "jogador": "Ana", "grupo": "reflexo-bomba",
     "data": "2026-12-01", "pontuacao": 135, "duracao": 30}
  ]
}
```

O Top 10 é obtido ordenando as jogadas recebidas por pontuação (decrescente) e exibindo as 10 primeiras.

### Como ver as chamadas HTTP e o JSON

No Android Studio, abra o **Logcat** e filtre por **`ReflexoAPI`**. São registrados a URL, o JSON enviado, o código HTTP e o JSON recebido de cada chamada.

## Estrutura do projeto

```
app/src/main/java/com/aluno/reflexobomba/
  MainActivity.java       tela inicial
  GameActivity.java       mecânica do jogo
  HistoricoActivity.java  histórico (RecyclerView)
  JogadaAdapter.java      adapter com destaque do top 3
  Jogada.java             modelo
  ApiClient.java          cliente HTTP/JSON (GET e POST)
  RecordeManager.java     SharedPreferences
app/src/main/res/layout/  activity_main, activity_game, activity_historico, item_jogada
```

## Como executar

1. Abra a pasta do projeto no **Android Studio** (File → Open) e aguarde o Gradle sincronizar.
2. Execute em um emulador ou aparelho com Android 7.0+ (API 24) **com internet**.
