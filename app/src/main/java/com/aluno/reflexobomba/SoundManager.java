package com.aluno.reflexobomba;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Áudio e vibração do jogo.
 * - SoundPool para os efeitos curtos (baixa latência)
 * - MediaPlayer para a música de fundo em loop
 * O botão de som liga/desliga tudo (som e vibração).
 */
public class SoundManager {

    private final Context ctx;
    private final SoundPool pool;
    private final Vibrator vibrador;
    private MediaPlayer musica;
    private boolean mudo;
    private float volumeMusica;   // 0.0 a 1.0

    public final int acerto, dourada, combo, bomba, fim, recorde;

    public SoundManager(Context context, boolean mudo, int volumeMusicaPercent) {
        this.ctx = context.getApplicationContext();
        this.mudo = mudo;
        this.volumeMusica = Math.max(0, Math.min(100, volumeMusicaPercent)) / 100f;

        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build();

        acerto = pool.load(ctx, R.raw.som_acerto, 1);
        dourada = pool.load(ctx, R.raw.som_dourada, 1);
        combo = pool.load(ctx, R.raw.som_combo, 1);
        bomba = pool.load(ctx, R.raw.som_bomba, 1);
        fim = pool.load(ctx, R.raw.som_fim, 1);
        recorde = pool.load(ctx, R.raw.som_recorde, 1);

        vibrador = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
    }

    public void tocar(int idSom) {
        if (!mudo) pool.play(idSom, 1f, 1f, 1, 0, 1f);
    }

    public void iniciarMusica() {
        if (mudo) return;
        if (musica == null) {
            musica = MediaPlayer.create(ctx, R.raw.musica_fundo);
            if (musica == null) return;
            musica.setLooping(true);
            musica.setVolume(volumeMusica, volumeMusica);
        }
        if (!musica.isPlaying()) musica.start();
    }

    public void pausarMusica() {
        if (musica != null && musica.isPlaying()) musica.pause();
    }

    public void pararMusica() {
        if (musica != null) {
            musica.release();
            musica = null;
        }
    }

    public void setMudo(boolean mudo) {
        this.mudo = mudo;
        if (mudo) pausarMusica();
    }

    public boolean isMudo() {
        return mudo;
    }

    @SuppressWarnings("deprecation")
    public void vibrar(long ms) {
        if (mudo || vibrador == null || !vibrador.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrador.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrador.vibrate(ms);
        }
    }

    public void liberar() {
        pararMusica();
        pool.release();
    }
}
