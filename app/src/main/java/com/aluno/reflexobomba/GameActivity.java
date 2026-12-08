package com.aluno.reflexobomba;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.AnimationDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;

import com.aluno.reflexobomba.databinding.ActivityGameBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Reflexo Bomba: estrelas e bombas surgem em posições aleatórias e somem rápido.
 *
 * - ⭐ estrela: +10 (+5 se for rápido) e aumenta o combo
 * - 🌟 dourada: +30, +2 segundos e +1 carga de sacudida (rara)
 * - 💣 bomba: perde pontos e 1 vida, zera o combo
 * - estrela que some sozinha também zera o combo
 * - 📳 sacudir o celular (acelerômetro) limpa todas as bombas da tela
 *
 * Os pontos são multiplicados pelo nível de dificuldade (x1, x2, x3).
 * A partida termina quando o tempo acaba ou as vidas chegam a zero.
 */
public class GameActivity extends AppCompatActivity implements SensorEventListener {

    // Chaves dos extras com o nome do pacote (boa prática da aula 7)
    public static final String EXTRA_APELIDO = "com.aluno.reflexobomba.APELIDO";
    public static final String EXTRA_DIFICULDADE = "com.aluno.reflexobomba.DIFICULDADE";

    private static final String TAG_BOMBA = "bomba";
    private static final int TICK_MS = 100;
    private static final int PTS_ESTRELA = 10;
    private static final int PTS_RAPIDO = 5;
    private static final int PTS_DOURADA = 30;
    private static final int PTS_BOMBA = 15;
    private static final int PTS_COMBO_NIVEL = 2;    // por nível de combo (a cada 5 acertos)
    private static final int TEMPO_BONUS_MS = 2000;
    private static final int CARGAS_INICIAIS = 2;
    private static final int CARGAS_MAX = 3;
    private static final int COR_AREA = 0x14000000;

    private ActivityGameBinding binding;
    private FrameLayout area;
    private TextView tvPontos, tvTempo, tvVidas;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private RecordeManager recordes;
    private SoundManager som;
    private PartidasDb bancoLocal;
    private Dificuldade dif;
    private String apelido;

    private SensorManager sensorManager;
    private Sensor acelerometro;
    private long ultimaSacudida = 0;

    private int pontos, vidas, combo, cargasPoder;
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
        binding = ActivityGameBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        recordes = new RecordeManager(this);
        som = new SoundManager(this, recordes.isMudo(), recordes.getVolumeMusica());
        bancoLocal = new PartidasDb(this);
        dif = Dificuldade.de(getIntent().getStringExtra(EXTRA_DIFICULDADE));
        apelido = getIntent().getStringExtra(EXTRA_APELIDO);
        if (apelido == null || apelido.isEmpty()) apelido = "Jogador";

        area = binding.areaJogo;
        tvPontos = binding.hud.tvPontos;     // campos do layout incluído com <include>
        tvTempo = binding.hud.tvTempo;
        tvVidas = binding.hud.tvVidas;

        // Acelerômetro (aula 8)
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        binding.btnDesistir.setOnClickListener(v -> confirmarDesistencia());
        binding.tvPoder.setOnClickListener(v -> usarPoder());   // alternativa ao sacudir (emulador)
        atualizarBotaoSom();
        binding.btnSom.setOnClickListener(v -> {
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

        AdsHelper.carregarIntersticial();   // deixa um anúncio de teste pronto para o fim da partida

        // Espera o layout para conhecer o tamanho da área de jogo.
        area.post(this::iniciarPartida);
    }

    // ------------------------------------------------------------ ciclo da partida

    private void iniciarPartida() {
        handler.removeCallbacksAndMessages(null);
        area.removeAllViews();
        pontos = 0;
        combo = 0;
        cargasPoder = CARGAS_INICIAIS;
        vidas = dif.vidas;
        restanteMs = dif.duracaoMs;
        decorridoMs = 0;
        encerrada = false;
        dialogAberto = false;
        binding.hud.progressTempo.setMax(dif.duracaoMs / TICK_MS);
        atualizarPontos();
        atualizarVidas();
        atualizarTempo();
        atualizarCombo();
        atualizarPoder();
        if (getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
            retomar();
        } else {
            pausadoPeloSistema = true;   // a tela saiu de cena: o onResume retoma depois
        }
    }

    private void retomar() {
        if (encerrada) return;
        rodando = true;
        som.iniciarMusica();
        if (acelerometro != null) {
            sensorManager.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_GAME);
        }
        handler.postDelayed(tick, TICK_MS);
        handler.postDelayed(spawner, 500);
    }

    private void pausar() {
        rodando = false;
        handler.removeCallbacksAndMessages(null);
        area.removeAllViews();   // alvos pendentes ficariam "congelados" sem o timer de expiração
        sensorManager.unregisterListener(this);   // só escuta o sensor enquanto joga (aula 8)
        som.pausarMusica();
    }

    private void encerrar(String motivo) {
        if (encerrada) return;
        encerrada = true;
        rodando = false;
        handler.removeCallbacksAndMessages(null);
        area.removeAllViews();
        sensorManager.unregisterListener(this);
        som.pararMusica();

        final int duracao = Math.max(1, (int) Math.round(decorridoMs / 1000.0));
        final boolean novoRecorde = pontos > 0 && recordes.atualizarSeRecorde(pontos);

        som.tocar(novoRecorde ? som.recorde : som.fim);

        // SQLite: guarda uma cópia local da partida (aula 9).
        bancoLocal.addPartida(apelido, ApiClient.hoje(), pontos, duracao, novoRecorde);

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
                .setPositiveButton("Jogar novamente", (d, w) -> {
                    AdsHelper.carregarIntersticial();
                    iniciarPartida();
                })
                .setNegativeButton("Tela inicial", (d, w) ->
                        // Transição natural: anúncio de teste e depois volta ao menu.
                        AdsHelper.mostrarIntersticial(this, this::voltarParaInicio))
                .show();
    }

    /** Volta ao menu limpando a pilha de Activities até a MainActivity (aula 7: flags). */
    private void voltarParaInicio() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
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
        if (bomba) alvo.setTag(TAG_BOMBA);   // para o poder de sacudir achar as bombas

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
                mostrarExplosao(cx, cy + tamanho / 2f);
                mostrarTextoFlutuante("-" + perda + " 💥", cx, cy, 0xFFFF4D5E);
            } else {
                combo++;
                int nivelCombo = Math.min(combo / 5, 5);
                boolean rapido = (SystemClock.uptimeMillis() - criadoEm) < vidaMs * 0.4;

                int ganho;
                if (dourada) {
                    ganho = PTS_DOURADA;
                    restanteMs = Math.min(restanteMs + TEMPO_BONUS_MS, dif.duracaoMs);
                    cargasPoder = Math.min(CARGAS_MAX, cargasPoder + 1);
                    atualizarTempo();
                    atualizarPoder();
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

    // ------------------------------------------------------- poder: sacudir o celular

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!rodando) return;
        float x = event.values[0], y = event.values[1], z = event.values[2];
        // Aceleração total em "g": parado ≈ 1, sacudindo passa de 2 (aula 8)
        double aceleracao = Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;
        long agora = SystemClock.elapsedRealtime();
        if (aceleracao > 2.2 && agora - ultimaSacudida > 800) {
            ultimaSacudida = agora;
            usarPoder();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // não usamos
    }

    /** Estoura todas as bombas que estão na tela, sem perder pontos nem vidas. */
    private void usarPoder() {
        if (!rodando || cargasPoder <= 0) return;

        List<View> bombas = new ArrayList<>();
        for (int i = 0; i < area.getChildCount(); i++) {
            View filho = area.getChildAt(i);
            if (TAG_BOMBA.equals(filho.getTag())) bombas.add(filho);
        }
        if (bombas.isEmpty()) {
            mostrarTextoFlutuante("Sem bombas na tela", area.getWidth() / 2f - dp(80),
                    area.getHeight() / 2f, 0xFFB8BEE6);
            return;   // não gasta carga
        }

        cargasPoder--;
        atualizarPoder();
        som.tocar(som.combo);
        som.vibrar(80);
        flashArea(0x66FFFFFF);
        mostrarTextoFlutuante("💨 Bombas limpas!", area.getWidth() / 2f - dp(90),
                area.getHeight() / 2f, 0xFFFFFFFF);

        for (final View bomba : bombas) {
            bomba.setOnClickListener(null);
            mostrarExplosao(bomba.getX() + bomba.getWidth() / 2f,
                    bomba.getY() + bomba.getHeight() / 2f);
            bomba.animate().alpha(0f).scaleX(0.2f).scaleY(0.2f).setDuration(200)
                    .withEndAction(() -> area.removeView(bomba)).start();
        }
    }

    // ---------------------------------------------------------------- feedback

    /** Explosão quadro a quadro com AnimationDrawable (aula 12). */
    private void mostrarExplosao(float cx, float cy) {
        final ImageView expl = new ImageView(this);
        expl.setBackgroundResource(R.drawable.anim_explosao);
        int lado = dp(96);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(lado, lado);
        lp.leftMargin = (int) (cx - lado / 2f);
        lp.topMargin = (int) (cy - lado / 2f);
        expl.setLayoutParams(lp);
        area.addView(expl);
        ((AnimationDrawable) expl.getBackground()).start();
        area.postDelayed(() -> area.removeView(expl), 320);
    }

    private void mostrarTextoFlutuante(String texto, float x, float y, int cor) {
        final TextView t = new TextView(this);
        t.setText(texto);
        t.setTextColor(cor);
        t.setTextSize(22);
        t.setTypeface(null, Typeface.BOLD);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = (int) Math.max(0, Math.min(x - dp(24), area.getWidth() - dp(150)));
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
        // ProgressBar (aula 12): barra do tempo restante
        binding.hud.progressTempo.setProgress((int) Math.max(0, restanteMs / TICK_MS));
    }

    private void atualizarCombo() {
        if (combo >= 2) {
            binding.tvCombo.setText("🔥 COMBO x" + combo);
            binding.tvCombo.setVisibility(View.VISIBLE);
            // Animação XML (res/anim/pop.xml) carregada com AnimationUtils (aula 7)
            binding.tvCombo.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pop));
        } else {
            binding.tvCombo.setVisibility(View.INVISIBLE);
        }
    }

    private void atualizarPoder() {
        binding.tvPoder.setText("📳 Sacuda: " + cargasPoder);
        binding.tvPoder.setAlpha(cargasPoder > 0 ? 1f : 0.4f);
    }

    private void atualizarBotaoSom() {
        binding.btnSom.setText(som.isMudo() ? "🔇" : "🔊");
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
        sensorManager.unregisterListener(this);
        som.liberar();
    }
}
