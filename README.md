# Reflexo Bomba

Trabalho final de Desenvolvimento de Aplicações Mobile. É um jogo Android feito em Java com layouts XML, onde aparecem estrelas e bombas na tela e você precisa tocar só nas estrelas antes que elas sumam.

Aluno: _(coloque seu nome e matrícula aqui)_

## Como o jogo funciona

Durante a partida, estrelas e bombas surgem em lugares aleatórios e ficam na tela por pouco tempo. O objetivo é fazer o máximo de pontos até o tempo acabar ou até perder todas as vidas.

- **Estrela (⭐):** vale 10 pontos, e ganha mais 5 se você tocar logo que ela aparece.
- **Estrela dourada (🌟):** é rara, vale 30 pontos, devolve 2 segundos no relógio e dá mais uma carga de sacudida.
- **Bomba (💣):** tira 15 pontos, custa uma vida, faz o celular vibrar e a tela tremer.
- **Combo:** cada estrela acertada em sequência aumenta o combo. A cada 5 acertos seguidos o bônus sobe um nível (+2 pontos por nível, até o nível 5). Encostar numa bomba ou deixar uma estrela escapar zera o combo.
- **Sacudir o celular:** usa o acelerômetro para estourar todas as bombas que estão na tela, sem perder ponto nem vida. Cada partida começa com 2 cargas (máximo de 3). No emulador dá para tocar no botão "Sacuda" no lugar de balançar.

Quanto mais pontos você faz, mais rápido os alvos aparecem e menos tempo ficam na tela, e a chance de vir bomba também aumenta um pouco.

### Dificuldade

O nível é escolhido na tela inicial e fica salvo para a próxima vez.

| Nível | Tempo | Vidas | Pontos |
|---|---|---|---|
| Fácil | 40 s | 4 | x1 |
| Normal | 30 s | 3 | x2 |
| Difícil | 25 s | 2 | x3 |

No Difícil os alvos também ficam menos tempo na tela e aparecem mais bombas. O multiplicador compensa isso, já que o recorde é um só para todos os níveis.

## Telas

**Tela inicial:** nome do jogo, recorde, foto e apelido do jogador, nível de dificuldade, volume da música, botão de nova partida, botão do histórico e um banner de anúncio de teste na parte de baixo. O apelido é obrigatório: se estiver vazio, aparece uma mensagem de erro no campo.

**Jogo:** pontos, tempo (com barra de progresso) e vidas no topo, combo e cargas de sacudida logo abaixo, e a área onde os alvos aparecem. O botão Desistir pede confirmação. Se o app for para segundo plano, a partida pausa sozinha e volta quando você retorna.

**Histórico de Jogadas:** os botões ficam na Activity e a lista é um Fragment com RecyclerView, que troca entre as 10 partidas mais recentes e o Top 10 de maiores pontuações. As três maiores pontuações da lista aparecem com medalha e cor de ouro, prata e bronze. Tocar numa partida abre a tela de detalhes. Se não houver registros ou a consulta falhar, aparece uma mensagem avisando.

**Detalhes da partida:** mostra jogador, pontos, data e duração, recebidos por Intent.

## O que usei da matéria

| Aula | Assunto | Onde está no projeto |
|---|---|---|
| 2 | Android Studio, projeto, eventos de clique | Todo o projeto, com listeners no Java (sem `android:onClick`) |
| 3 | Componentes e formulários | `EditText` do apelido com validação (`setError`), `ImageView` da foto, `SeekBar` do volume, `RadioGroup` da dificuldade |
| 3 e 4 | Layouts | `ConstraintLayout` na tela inicial e no painel do jogo, `LinearLayout`, `FrameLayout`, `ScrollView` |
| 4 | Áudio | `MediaPlayer` na música de fundo (arquivo em `res/raw`, `release()` no `onDestroy`) |
| 4 a 9 | ViewBinding | Todas as telas, o Fragment e o adapter usam binding, sem `findViewById` |
| 5 e 6 | RecyclerView | `JogadaAdapter` e `ViewHolder`, clique em cada item, animação de entrada da lista |
| 6 | Ciclo de vida | `onPause` e `onResume` pausam e retomam a partida, `onSaveInstanceState` guarda a aba do histórico |
| 7 | Intents e pilha | Extras com chaves de pacote completo, `FLAG_ACTIVITY_CLEAR_TOP` ao voltar ao menu |
| 7 | Animações | Animações em XML (`fade_in`, `pop`, `layoutAnimation`) e `ViewPropertyAnimator` / `ObjectAnimator` no código |
| 8 | Fragments | `ListaJogadasFragment`, trocado com `FragmentManager.replace()` |
| 8 | Sensores | Acelerômetro (`SensorManager`) para sacudir e limpar as bombas, listener registrado e removido com o ciclo de vida |
| 9 | SQLite | `PartidasDb` guarda cada partida jogada no aparelho |
| 10 | WebService REST e JSON | `ApiClient` com `HttpURLConnection`, `ExecutorService` e `Handler`, JSON com `org.json` |
| 11 | Câmera | Foto de perfil com `ActivityResultContracts.TakePicture` e `FileProvider` |
| 11 | AdMob | Banner e intersticial, usando só IDs de teste |
| 12 | SharedPreferences | Recorde, apelido, dificuldade, som e volume |
| 12 | Handler, Thread e ProgressBar | Laço do jogo com `Handler`, barra de progresso do tempo, explosão em animação quadro a quadro (`AnimationDrawable`) |
| 12 | Armazenamento interno | A foto de perfil fica na pasta privada do app |
| 13 | Include | O painel superior da partida é um layout separado (`hud_partida.xml`) reaproveitado com `<include>` |

Também usei `AlertDialog` (fim de partida e desistência) e `Toast`.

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
  "data": "2026-12-08",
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
     "data": "2026-12-08", "pontuacao": 135, "duracao": 30}
  ]
}
```

Como o serviço devolve as partidas por ordem de data, o Top 10 é montado no próprio app, ordenando por pontuação e pegando as dez primeiras.

### Sem internet

O recorde local é salvo antes de tentar enviar para o servidor. Se a internet falhar, o jogo continua funcionando normalmente e aparece um aviso de que a partida não foi registrada.

Cada partida também é gravada em um banco SQLite no aparelho. O histórico sempre consulta o WebService primeiro. Só quando a consulta falha é que a tela mostra essas partidas locais, com um aviso dizendo que a consulta ao servidor não funcionou.

### Ver as chamadas HTTP

No Logcat do Android Studio, filtrando por `ReflexoAPI`, aparecem a URL de cada chamada, o JSON enviado, o código de resposta e o JSON recebido.

## Anúncios

Os anúncios são do AdMob e usam apenas os IDs de teste oficiais do Google. O banner fica na tela inicial e o intersticial aparece quando se volta da partida para o menu. Se o anúncio não carregar, o app segue normalmente.

## Estrutura

```
app/src/main/java/com/aluno/reflexobomba/
  MainActivity.java          tela inicial, foto, volume
  GameActivity.java          a partida
  HistoricoActivity.java     hospeda o Fragment do histórico
  ListaJogadasFragment.java  lista (RecyclerView) de partidas
  DetalhesActivity.java      detalhes de uma partida
  JogadaAdapter.java         adapter da lista
  Jogada.java                modelo de uma partida
  Dificuldade.java           parâmetros de cada nível
  ApiClient.java             GET e POST
  PartidasDb.java            SQLite
  RecordeManager.java        SharedPreferences
  SoundManager.java          sons, música e vibração
  AdsHelper.java             AdMob
app/src/main/res/raw/        sons e música (.wav)
```

Os sons foram gerados por um script em Python (ondas simples, estilo videogame antigo), então não há áudio de terceiros.

## Como rodar

Abrir a pasta do projeto no Android Studio, esperar o Gradle sincronizar e rodar em um emulador ou celular com Android 7.0 ou mais novo (API 24). Precisa de internet para registrar e consultar as partidas e para o AdMob carregar o anúncio de teste.
