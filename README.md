# Reflexo Bomba

Jogo Android desenvolvido em Java e XML como trabalho final da disciplina de Desenvolvimento de Aplicações Mobile. A premissa é simples: estrelas e bombas pipocam na tela e você precisa tocar apenas nas estrelas antes que elas desapareçam.

**Autor:** *(coloque seu nome e matrícula aqui)*

## Como funciona

Durante a partida, os alvos aparecem em posições aleatórias e somem rápido. O objetivo é acumular o máximo de pontos antes do cronômetro zerar ou de você perder todas as vidas.

- **Estrela (⭐):** vale 10 pontos. Se você tocar nela logo que aparece, ganha +5 de bônus pelo reflexo rápido.
- **Estrela dourada (🌟):** bem mais rara, dá 30 pontos, devolve 2 segundos no relógio e recarrega uma sacudida.
- **Bomba (💣):** tira 15 pontos, consome uma vida, faz o celular vibrar e treme a tela.
- **Sistema de Combo:** cada estrela acertada em sequência aumenta o combo. A cada 5 acertos seguidos, você ganha um bônus progressivo (+2 pontos por nível, até o nível 5). Errar deixando uma estrela escapar ou acertar uma bomba zera tudo.
- **Sacudir para limpar:** usa o acelerômetro do aparelho para detonar todas as bombas da tela sem perder pontos nem vidas. Você começa com 2 cargas (limite máximo de 3). Para facilitar os testes no emulador, também existe um botão "Sacuda" na interface.

Conforme sua pontuação sobe, o jogo acelera: os alvos surgem mais rápido, duram menos tempo na tela e a chance de aparecerem bombas aumenta.

### Níveis de Dificuldade

Você escolhe a dificuldade na tela inicial e o app salva a preferência para as próximas sessões:

| Nível | Tempo | Vidas | Multiplicador |
|---|---|---|---|
| Fácil | 40 s | 4 | 1x |
| Normal | 30 s | 3 | 2x |
| Difícil | 25 s | 2 | 3x |

No modo **Difícil**, os alvos somem ainda mais rápido e há mais bombas em tela, mas o multiplicador de 3x compensa o risco — especialmente porque o ranking de recordes é único para todas as dificuldades.

## Funcionalidades e Telas

- **Tela Inicial:** Exibe o título, seu recorde atual, foto de perfil e apelido do jogador, seletor de dificuldade, controle de volume da música, botões para iniciar ou ver o histórico e um banner de anúncio no rodapé. O apelido é obrigatório (o campo avisa caso tente jogar em branco).
- **Tela de Jogo:** Traz o placar, barra de progresso do tempo e vidas no topo, seguidos pelo contador de combo e cargas de sacudida. O botão *Desistir* pede confirmação para evitar toques acidentais. Se você minimizar o app ou receber uma ligação, a partida pausa automaticamente e retoma quando você voltar.
- **Histórico de Jogadas:** A Activity gerencia os filtros no topo enquanto um Fragment com `RecyclerView` exibe a lista, alternando entre as **10 partidas mais recentes** e o **Top 10 maiores pontuações** (com destaque em ouro, prata e bronze para o pódio). Tocar em qualquer partida abre seus detalhes. Caso não haja dados ou a rede falhe, uma mensagem informativa aparece na tela.
- **Detalhes da Partida:** Tela simples que recebe os dados via `Intent` e exibe o jogador, pontuação final, data e duração exata da partida.

## Conceitos aplicados no código

Para construir o jogo, apliquei os principais tópicos vistos ao longo do semestre:

| Aula | Tópico | Como foi aplicado |
|---|---|---|
| 2 | Eventos e Android Studio | Listeners configurados diretamente no Java (sem `android:onClick` no XML). |
| 3 | Componentes e formulários | Validação de `EditText` (`setError`), `ImageView` para avatar, `SeekBar` de volume e `RadioGroup` de nível. |
| 3 e 4 | Layouts | Combinação de `ConstraintLayout` (menu e HUD), `LinearLayout`, `FrameLayout` e `ScrollView`. |
| 4 | Áudio | `MediaPlayer` para a trilha sonora (arquivos em `res/raw`) com limpeza de memória (`release()`) no `onDestroy`. |
| 4 a 9 | ViewBinding | Utilizado em todas as Activities, Fragments e Adapters, eliminando chamadas de `findViewById`. |
| 5 e 6 | RecyclerView | Implementado em `JogadaAdapter` com `ViewHolder`, clique nos itens e animação de entrada. |
| 6 | Ciclo de vida | `onPause` e `onResume` gerenciam a pausa automática do jogo; `onSaveInstanceState` mantém a aba ativa no histórico. |
| 7 | Intents e pilha de telas | Passagem de dados com chaves completas e uso de `FLAG_ACTIVITY_CLEAR_TOP` ao retornar para o menu. |
| 7 | Animações | Animações declarativas em XML (`fade_in`, `pop`, `layoutAnimation`) e via código (`ViewPropertyAnimator` / `ObjectAnimator`). |
| 8 | Fragments | `ListaJogadasFragment` gerenciado dinamicamente via `FragmentManager.replace()`. |
| 8 | Sensores | Leitura do acelerômetro (`SensorManager`) para a mecânica de sacudir, respeitando o ciclo de vida da tela. |
| 9 | Banco de dados SQLite | `PartidasDb` armazena o histórico local de todas as partidas jogadas no dispositivo. |
| 10 | WebService REST e JSON | `ApiClient` feito com `HttpURLConnection`, rodando em background com `ExecutorService`/`Handler` e parsing com `org.json`. |
| 11 | Câmera | Captura da foto de perfil usando `ActivityResultContracts.TakePicture` e `FileProvider`. |
| 11 | Monetização (AdMob) | Banner na tela inicial e intersticial ao sair da partida, configurados apenas com IDs de teste do Google. |
| 12 | SharedPreferences | Persistência de recorde, apelido, dificuldade escolhida e configurações de áudio. |
| 12 | Threads e Handlers | Game loop controlado via `Handler`, atualização da barra de tempo e explosões quadro a quadro (`AnimationDrawable`). |
| 12 | Armazenamento interno | A foto tirada pela câmera é salva no diretório privado do aplicativo. |
| 13 | Reaproveitamento de layout | O painel superior da partida (`hud_partida.xml`) foi modularizado e inserido com a tag `<include>`. |

Além disso, o projeto conta com `AlertDialog` para confirmações e `Toast` para feedbacks rápidos.

## Integração com a API (WebService)

O app se comunica com o WebService disponibilizado para a disciplina (`https://ferdinandizdoom.com/trabalho_final/api/jogadas.php`). Para isolar os dados deste jogo dos demais projetos da turma, todas as requisições enviam o parâmetro `grupo` definido como `reflexo-bomba` (constante `GRUPO` no `ApiClient`). Tudo roda fora da *Main Thread* para não travar a interface.

### Enviando resultados (POST)

Ao fim de cada partida, o app dispara um JSON neste formato:

```json
{
  "jogador": "Ana",
  "grupo": "reflexo-bomba",
  "data": "2026-12-08",
  "pontuacao": 135,
  "duracao": 30,
  "novo_recorde": true
}
```

O campo `duracao` marca o tempo real sobrevivido em segundos. Como o enunciado pedia o envio da flag `novo_recorde` (mesmo ela não constando na documentação base da API), o app a envia por padrão; caso o servidor rejeite o payload por conta desse campo extra, o código faz um *fallback* automático e reenvia sem ele.

### Buscando o ranking (GET)

Para montar as listas da tela de histórico, o app faz duas consultas distintas:
- **Recentes:** `GET .../jogadas.php?grupo=reflexo-bomba&limite=10`
- **Top 10:** `GET .../jogadas.php?grupo=reflexo-bomba&limite=1000`

Como a API retorna os registros ordenados apenas por data, para o Top 10 o aplicativo puxa um lote maior e faz a ordenação por pontuação localmente antes de filtrar os 10 melhores.

A resposta esperada segue esta estrutura:

```json
{
  "sucesso": true,
  "jogadas": [
    {
      "id": 7,
      "jogador": "Ana",
      "grupo": "reflexo-bomba",
      "data": "2026-12-08",
      "pontuacao": 135,
      "duracao": 30
    }
  ]
}
```

### Funcionamento Offline e Debug

O jogo não depende de internet para funcionar:
1. **Salvamento:** O recorde e os dados da partida são gravados localmente (SharedPreferences e SQLite) antes de qualquer tentativa de envio. Se a rede cair, o jogador recebe apenas um aviso de que o placar não subiu para o servidor.
2. **Fallback no Histórico:** A tela sempre tenta buscar os dados online primeiro. Se a requisição falhar, ela carrega automaticamente o histórico salvo no SQLite do aparelho e exibe um aviso de modo offline.
3. **Logs:** Para acompanhar o tráfego de rede durante os testes, basta filtrar o **Logcat** do Android Studio pela tag `ReflexoAPI` — lá aparecem as URLs chamadas, os JSONs enviados/recebidos e os códigos HTTP.

## Anúncios

Implementados via SDK do AdMob utilizando estritamente os IDs de teste oficiais do Google. O banner fica fixo na tela inicial e o anúncio intersticial é exibido na transição de volta ao menu após uma partida. Caso não haja conexão ou o anúncio falhe ao carregar, o fluxo de navegação segue sem interrupções.

## Organização dos arquivos

```text
app/src/main/java/com/aluno/reflexobomba/
├── MainActivity.java          # Menu inicial, câmera e controle de volume
├── GameActivity.java          # Loop principal e lógica do jogo
├── HistoricoActivity.java     # Tela container do histórico
├── ListaJogadasFragment.java  # Fragment com a lista (RecyclerView)
├── DetalhesActivity.java      # Exibição detalhada de uma partida
├── JogadaAdapter.java         # Adapter e ViewHolder do RecyclerView
├── Jogada.java                # Classe modelo (POJO)
├── Dificuldade.java           # Enum/configurações dos níveis
├── ApiClient.java             # Comunicação REST (GET e POST)
├── PartidasDb.java            # Gerenciamento do banco SQLite
├── RecordeManager.java        # Persistência via SharedPreferences
├── SoundManager.java          # Efeitos sonoros, música e vibração
└── AdsHelper.java             # Configuração dos anúncios AdMob

app/src/main/res/raw/          # Arquivos de áudio (.wav)
```




