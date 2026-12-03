# Reflexo Bomba

Trabalho final de Desenvolvimento de Aplicações Mobile. É um joguinho Android feito em Java com layouts XML, onde aparecem estrelas e bombas na tela e você precisa tocar só nas estrelas antes que elas sumam.

Aluno: _(coloque seu nome e matrícula aqui)_

## Como o jogo funciona

Durante a partida, estrelas e bombas surgem em lugares aleatórios e ficam na tela por pouco tempo. O objetivo é fazer o máximo de pontos até o tempo acabar ou até perder todas as vidas.

- **Estrela (⭐):** vale 10 pontos, e ganha mais 5 se você tocar logo que ela aparece.
- **Estrela dourada (🌟):** é rara, vale 30 pontos e ainda devolve 2 segundos no relógio.
- **Bomba (💣):** tira 15 pontos, custa uma vida, faz o celular vibrar e a tela tremer.
- **Combo:** cada estrela acertada em sequência aumenta o combo. A cada 5 acertos seguidos o bônus sobe um nível (+2 pontos por nível, até o nível 5). Encostar numa bomba ou deixar uma estrela escapar zera o combo.

Quanto mais pontos você faz, mais rápido os alvos aparecem e menos tempo eles ficam na tela, e a chance de vir bomba também aumenta um pouco.

### Dificuldade

Dá pra escolher o nível na tela inicial. A escolha fica salva para a próxima vez.

| Nível | Tempo | Vidas | Pontos |
|---|---|---|---|
| Fácil | 40 s | 4 | x1 |
| Normal | 30 s | 3 | x2 |
| Difícil | 25 s | 2 | x3 |

No Difícil os alvos também ficam menos tempo na tela e aparecem mais bombas. O multiplicador existe para compensar isso, porque o recorde é um só para todos os níveis.

### Sons e vibração

O jogo tem efeitos sonoros para acerto, estrela dourada, combo, bomba, fim de jogo e novo recorde, mais uma música de fundo em loop. Os sons foram gerados por um script em Python (ondas simples, estilo videogame antigo), então não tem nenhum arquivo de áudio de terceiros. Tem um botão de som na tela inicial e outro dentro da partida, e a opção fica salva. O mudo também desliga a vibração.

## Telas

**Tela inicial:** nome do jogo, recorde, apelido, nível de dificuldade, botão de nova partida e botão do histórico.

**Jogo:** pontos, tempo e vidas no topo, combo logo abaixo, e a área onde os alvos aparecem. O botão Desistir pede confirmação antes de sair. Se o app for para segundo plano, a partida pausa sozinha e volta quando você retorna.

**Histórico de Jogadas:** lista feita com RecyclerView, com as 10 partidas mais recentes ou o Top 10 de maiores pontuações, você escolhe nos botões do topo. As três maiores pontuações da lista aparecem com medalha e cor de ouro, prata e bronze. Se o servidor não responder ou não tiver nenhuma partida, aparece uma mensagem avisando.

## O que usei da matéria

- **SharedPreferences** (`RecordeManager`): recorde, apelido, nível e configuração de som. O recorde aparece na tela inicial e continua lá depois de fechar o app.
- **AlertDialog** (`GameActivity`): um no fim da partida, com a pontuação final e as opções de jogar de novo ou voltar, e outro para confirmar a desistência.
- **RecyclerView** (`HistoricoActivity` e `JogadaAdapter`): o histórico, com os itens entrando com animação.
- **WebService com JSON** (`ApiClient`): POST e GET, explicados abaixo.
- **Eventos e navegação:** cliques nos alvos e botões, três Activities ligadas por Intent (o apelido e o nível vão como extras).
- **Áudio** (`SoundManager`): `SoundPool` para os efeitos curtos e `MediaPlayer` para a música.
- **Animações:** `ViewPropertyAnimator` e `ObjectAnimator` nos alvos, nos pontos, na tremida da tela e no título do menu, além de animação em XML na lista.
- **Ciclo de vida:** pausa e retomada da partida em `onPause` e `onResume`, e liberação do áudio em `onDestroy`.

## Integração com o WebService

Usei o serviço que o professor disponibilizou:

`https://ferdinandizdoom.com/trabalho_final/api/jogadas.php`

O campo opcional `grupo` está com o valor `reflexo-bomba` (constante `GRUPO` no `ApiClient`), para o app só enxergar as partidas deste jogo e não as dos colegas. As chamadas rodam fora da thread principal para não travar a tela, e o resultado volta para a thread da interface.

### POST: registrar a partida

Quando a partida termina, o app envia:

```
{
  "jogador": "Ana",
  "grupo": "reflexo-bomba",
  "data": "2026-12-05",
  "pontuacao": 135,
  "duracao": 30,
  "novo_recorde": true
}
```

`duracao` é o tempo realmente jogado, em segundos. O campo `novo_recorde` não está na documentação do serviço, mas o enunciado do trabalho pede a indicação de novo recorde, então enviei mesmo assim. Se o servidor recusar a requisição por causa desse campo, o app tenta de novo sem ele.

### GET: consultar o histórico

```
GET .../jogadas.php?grupo=reflexo-bomba&limite=10      (recentes)
GET .../jogadas.php?grupo=reflexo-bomba&limite=1000    (para montar o Top 10)
```

A resposta tem este formato:

```
{
  "sucesso": true,
  "jogadas": [
    {"id": 7, "jogador": "Ana", "grupo": "reflexo-bomba",
     "data": "2026-12-05", "pontuacao": 135, "duracao": 30}
  ]
}
```

Como o serviço devolve as partidas por ordem de data, o Top 10 é montado no próprio app, ordenando por pontuação e pegando as dez primeiras.

### Sem internet

O recorde local é salvo antes de tentar enviar para o servidor. Então, se a internet falhar, o jogo continua funcionando normalmente e só aparece um aviso de que a partida não foi registrada.

### Ver as chamadas HTTP

No Logcat do Android Studio, filtrando por `ReflexoAPI`, aparecem a URL de cada chamada, o JSON enviado, o código de resposta e o JSON recebido.

## Estrutura

```
app/src/main/java/com/aluno/reflexobomba/
  MainActivity.java       tela inicial
  GameActivity.java       a partida
  HistoricoActivity.java  histórico
  JogadaAdapter.java      adapter da lista
  Jogada.java             modelo de uma partida
  Dificuldade.java        parâmetros de cada nível
  ApiClient.java          GET e POST
  RecordeManager.java     SharedPreferences
  SoundManager.java       sons, música e vibração
app/src/main/res/raw/     sons e música (.wav)
```

## Como rodar

Abrir a pasta do projeto no Android Studio, esperar o Gradle sincronizar e rodar em um emulador ou celular com Android 7.0 ou mais novo (API 24). Precisa de internet para registrar e consultar as partidas.
