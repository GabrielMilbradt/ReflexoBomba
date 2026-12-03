package com.aluno.reflexobomba;

import android.animation.ObjectAnimator;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Random;

/**
 * Reflexo Bomba: estrelas e bombas surgem em posições aleatórias e somem rápido.
 *
 * - ⭐ estrela: +10 (+5 se for rápido) e aumenta o combo
 * - 🌟 dourada: +30, +2 segundos de tempo (rara)
 * - 💣 bomba: perde pontos e 1 vida, zera o combo
 * - estrela que some sozinha também zera o combo
 *
 * Os pontos são multiplicados pelo nível de dificuldade (x1, x2, x3).
 * A partida termina quando o tempo acaba ou as vidas chegam a zero.
 */
public class GameActivity extends AppCompatActivity {

    public static final String EXTRA_APELIDO = "apelido";
    public static final String EXTRA_DIFICULDADE = "dificuldade";

    private static final int TICK_MS = 100;
    private static final int PTS_ESTRELA = 10;
    private static final int PTS_RAPIDO = 5;
    private static final int PTS_DOURADA = 30;
    private static final int PTS_BOMBA = 15;
    private static final int PTS_COMBO_NIVEL = 2;    // por nível de combo (a cada 5 acertos)
    private static final int TEMPO_BONUS_MS = 2000;
    private static final int COR_AREA = 0x14000000;

    private FrameLayout area;
    private TextView tvPontos, tvTempo, tvVidas, tvCombo, btnSom;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private RecordeManager recordes;
    private SoundManager som;
    private Dificuldade dif;
    private String apelido;

    private int pontos, vidas, combo;
    private long restanteMs, decorridoMs;
    private boolean rodando, encerrada, dialogAberto, pausadoPeloSistema;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!rodando) return;
            restanteMs -= TICK_MS;
            decorridoMs += TICK_MS;
            atualizarTempo();
            if (restanteMs <= 0) {
                encerrar("⏱ Tempo esgotado!");
            } else {
                handler.postDelayed(this, TICK_MS);
            }
        }
    };

    private final Runnable spawner = new Runnable() {
        @Override
        public void run() {
            if (!rodando) return;
            criarAlvo();
            int p = Math.max(0, pontos / dif.multiplicador);
            long proximo = Math.max(450, 900 - p * 4L);   // acelera conforme a pontuação
            handler.postDelayed(this, proximo);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        recordes = new RecordeManager(this);
        som = new SoundManager(this, recordes.isMudo());
        dif = Dificuldade.de(getIntent().getStringExtra(EXTRA_DIFICULDADE));
        apelido = getIntent().getStringExtra(EXTRA_APELIDO);
        if (apelido == null || apelido.isEmpty()) apelido = "Jogador";

        area = findViewById(R.id.areaJogo);
        tvPontos = findViewById(R.id.tvPontos);
        tvTempo = findViewById(R.id.tvTempo);
        tvVidas = findViewById(R.id.tvVidas);
        tvCombo = findViewById(R.id.tvCombo);
        btnSom = findViewById(R.id.btnSom);

        findViewById(R.id.btnDesistir).setOnClickListener(v -> confirmarDesistencia());
        atualizarBotaoSom();
        btnSom.setOnClickListener(v -> {
            boolean novoMudo = !som.isMudo();
            som.setMudo(novoMudo);
            recordes.setMudo(novoMudo);
            atualizarBotaoSom();
            if (!novoMudo && rodando) som.iniciarMusica();
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (encerrada) finish();
                else confirmarDesistencia();
            }
        });

        // Espera o layout para conhecer o tamanho da área de jogo.
        area.post(this::iniciarPartida);
    }

    // ------------------------------------------------------------ ciclo da partida

    private void iniciarPartida() {
        handler.removeCallbacksAndMessages(null);
        area.removeAllViews();
        pontos = 0;
        combo = 0;
        vidas = dif.vidas;
        restanteMs = dif.duracaoMs;
        decorridoMs = 0;
        encerrada = false;
        dialogAberto = false;
        atualizarPontos();
        atualizarVidas();
        atualizarTempo();
        atualizarCombo();
        retomar();
    }

    private void retomar() {
        if (encerrada) return;
        rodando = true;
        som.iniciarMusica();
        handler.postDelayed(tick, TICK_MS);
        handler.postDelayed(spawner, 500);
    }

    private void pausar() {
        rodando = false;
        handler.removeCallbacksAndMessages(null);
        area.removeAllViews();   // alvos pendentes ficariam "congelados" sem o timer de expiração
        som.pausarMusica();
    }

    private void encerrar(String motivo) {
        if (encerrada) return;
        encerrada = true;
        rodando = false;
        handler.removeCallbacksAndMessages(null);
        area.removeAllViews();
        som.pararMusica();

        final int duracao = Math.max(1, (int) Math.round(decorridoMs / 1000.0));
        final boolean novoRecorde = pontos > 0 && recordes.atualizarSeRecorde(pontos);

        som.tocar(novoRecorde ? som.recorde : som.fim);

        // WebService: o jogo continua funcionando mesmo se este envio falhar.
        ApiClient.registrarPartida(apelido, pontos, duracao, novoRecorde,
                new ApiClient.Callback<Void>() {
                    @Override
                    public void onSuccess(Void r) {
                        if (!isFinishing()) Toast.makeText(GameActivity.this,
                                "Partida registrada no servidor ✔", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String msg) {
                        if (!isFinishing()) Toast.makeText(GameActivity.this,
                                "Sem conexão com o servidor. Recorde salvo apenas no aparelho.",
                                Toast.LENGTH_LONG).show();
                    }
                });

        mostrarFimDeJogo(motivo, novoRecorde);
    }

    private void mostrarFimDeJogo(String motivo, boolean novoRecorde) {
        dialogAberto = true;
        String msg = motivo + "\n\nPontuação final: " + pontos
                + "\nNível: " + dif.rotulo
                + "\nRecorde: " + recordes.getRecorde()
                + (novoRecorde ? "\n\n🏆 Novo recorde!" : "");

        new AlertDialog.Builder(this)
                .setTitle("Fim de jogo")
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton("Jogar novamente", (d, w) -> iniciarPartida())
                .setNegativeButton("Tela inicial", (d, w) -> finish())
                .show();
    }

    private void confirmarDesistencia() {
        if (encerrada || dialogAberto) return;
        dialogAberto = true;
        pausar();
        new AlertDialog.Builder(this)
                .setTitle("Desistir da partida?")
                .setMessage("A partida atual não será registrada.")
                .setPositiveButton("Desistir", (d, w) -> { encerrada = true; finish(); })
                .setNegativeButton("Continuar", (d, w) -> { dialogAberto = false; retomar(); })
                .setOnCancelListener(d -> { dialogAberto = false; retomar(); })
                .show();
    }

    // ------------------------------------------------------------------- alvos

    private void criarAlvo() {
        int w = area.getWidth(), h = area.getHeight();
        final int tamanho = dp(72);
        if (w <= tamanho || h <= tamanho) return;

        int p = Math.max(0, pontos / dif.multiplicador);
        float chanceBomba = dif.chanceBomba + Math.min(0.15f, p / 600f);
        final boolean bomba = rnd.nextFloat() < chanceBomba;
        final boolean dourada = !bomba && rnd.nextFloat() < 0.08f;

        long base = Math.max(650, 1500 - p * 6L);
        long vida = (long) (base * dif.fatorVida);
        if (dourada) vida = (long) (vida * 0.7f);
        final long vidaMs = vida;

        final TextView alvo = new TextView(this);
        alvo.setText(bomba ? "💣" : (dourada ? "🌟" : "⭐"));
        alvo.setTextSize(34);
        alvo.setGravity(Gravity.CENTER);
        alvo.setBackgroundResource(bomba ? R.drawable.bg_alvo_bomba
                : (dourada ? R.drawable.bg_alvo_dourada : R.drawable.bg_alvo_estrela));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(tamanho, tamanho);
        lp.leftMargin = rnd.nextInt(w - tamanho);
        lp.topMargin = rnd.nextInt(h - tamanho);
        alvo.setLayoutParams(lp);

        alvo.setScaleX(0f);
        alvo.setScaleY(0f);
        area.addView(alvo);
        alvo.animate().scaleX(1f).scaleY(1f).setDuration(150).start();

        final long criadoEm = SystemClock.uptimeMillis();

        final Runnable expirar = new Runnable() {
            @Override
            public void run() {
                if (alvo.getParent() == null) return;
                alvo.setOnClickListener(null);
                if (!bomba) {          // deixar uma estrela escapar quebra o combo
                    combo = 0;
                    atualizarCombo();
                }
                alvo.animate().alpha(0f).scaleX(0.3f).scaleY(0.3f).setDuration(150)
                        .withEndAction(() -> area.removeView(alvo)).start();
            }
        };
        handler.postDelayed(expirar, vidaMs);

        alvo.setOnClickListener(v -> {
            if (!rodando || alvo.getParent() == null) return;
            handler.removeCallbacks(expirar);
            alvo.setOnClickListener(null);

            float cx = alvo.getX() + tamanho / 2f;
            float cy = alvo.getY();

            if (bomba) {
                int perda = PTS_BOMBA * dif.multiplicador;
                pontos = Math.max(0, pontos - perda);
                vidas--;
                combo = 0;
                atualizarVidas();
                atualizarCombo();
                som.tocar(som.bomba);
                som.vibrar(200);
                tremerTela();
                flashArea(0x66FF4D5E);
                mostrarTextoFlutuante("-" + perda + " 💥", cx, cy, 0xFFFF4D5E);
            } else {
                combo++;
                int nivelCombo = Math.min(combo / 5, 5);
                boolean rapido = (SystemClock.uptimeMillis() - criadoEm) < vidaMs * 0.4;

                int ganho;
                if (dourada) {
                    ganho = PTS_DOURADA;
                    restanteMs = Math.min(restanteMs + TEMPO_BONUS_MS, dif.duracaoMs);
                    atualizarTempo();
                    som.tocar(som.dourada);
                    som.vibrar(40);
                } else {
                    ganho = PTS_ESTRELA + (rapido ? PTS_RAPIDO : 0);
                    som.tocar(som.acerto);
                }
                ganho = (ganho + nivelCombo * PTS_COMBO_NIVEL) * dif.multiplicador;
                pontos += ganho;
                atualizarCombo();

                flashArea(dourada ? 0x55FFFFFF : 0x44FFC83D);
                String extra = dourada ? " 🌟 +2s" : (rapido ? " ⚡" : "");
                mostrarTextoFlutuante("+" + ganho + extra, cx, cy, 0xFFFFD54F);

                if (combo % 5 == 0) {   // a cada 5 acertos seguidos
                    som.tocar(som.combo);
                    mostrarTextoFlutuante("COMBO x" + combo + "!", area.getWidth() / 2f - dp(60),
                            area.getHeight() / 2f, 0xFFFF9F43);
                }
            }
            atualizarPontos();

            alvo.animate().scaleX(1.6f).scaleY(1.6f).alpha(0f).setDuration(180)
                    .withEndAction(() -> area.removeView(alvo)).start();

            if (vidas <= 0) encerrar("💥 Suas vidas acabaram!");
        });
    }

    // ---------------------------------------------------------------- feedback

    private void mostrarTextoFlutuante(String texto, float x, float y, int cor) {
        final TextView t = new TextView(this);
        t.setText(texto);
        t.setTextColor(cor);
        t.setTextSize(22);
        t.setTypeface(null, Typeface.BOLD);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = (int) Math.max(0, Math.min(x - dp(24), area.getWidth() - dp(140)));
        lp.topMargin = (int) Math.max(0, y);
        t.setLayoutParams(lp);
        area.addView(t);
        t.animate().translationYBy(-dp(60)).alpha(0f).setDuration(650)
                .withEndAction(() -> area.removeView(t)).start();
    }

    private void tremerTela() {
        float d = dp(10);
        ObjectAnimator a = ObjectAnimator.ofFloat(area, "translationX",
                0f, -d, d, -d / 2, d / 2, 0f);
        a.setDuration(300);
        a.start();
    }

    private void flashArea(int cor) {
        area.setBackgroundColor(cor);
        area.postDelayed(() -> area.setBackgroundColor(COR_AREA), 120);
    }

    private void atualizarPontos() {
        tvPontos.setText(String.valueOf(pontos));
        tvPontos.animate().scaleX(1.25f).scaleY(1.25f).setDuration(80)
                .withEndAction(() -> tvPontos.animate().scaleX(1f).scaleY(1f).setDuration(80).start())
                .start();
    }

    private void atualizarVidas() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < dif.vidas; i++) sb.append(i < vidas ? "❤️" : "🖤");
        tvVidas.setText(sb.toString());
    }

    private void atualizarTempo() {
        int s = (int) Math.ceil(Math.max(0, restanteMs) / 1000.0);
        tvTempo.setText(String.valueOf(s));
        tvTempo.setTextColor(s <= 5 ? 0xFFFF4D5E : 0xFFFFFFFF);
    }

    private void atualizarCombo() {
        if (combo >= 2) {
            tvCombo.setText("🔥 COMBO x" + combo);
            tvCombo.setVisibility(View.VISIBLE);
        } else {
            tvCombo.setVisibility(View.INVISIBLE);
        }
    }

    private void atualizarBotaoSom() {
        btnSom.setText(som.isMudo() ? "🔇" : "🔊");
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    // ------------------------------------------------------- ciclo de vida

    @Override
    protected void onPause() {
        super.onPause();
        if (rodando && !encerrada) {
            pausar();
            pausadoPeloSistema = true;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pausadoPeloSistema) {
            pausadoPeloSistema = false;
            if (!encerrada && !dialogAberto) retomar();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        som.liberar();
    }
}
