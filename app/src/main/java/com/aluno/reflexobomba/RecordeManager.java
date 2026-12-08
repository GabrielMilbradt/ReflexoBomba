package com.aluno.reflexobomba;

import android.content.Context;
import android.content.SharedPreferences;

/** Persistência local (SharedPreferences): recorde, apelido, dificuldade e som. */
public class RecordeManager {
    private static final String PREFS = "reflexo_prefs";
    private static final String KEY_RECORDE = "recorde";
    private static final String KEY_APELIDO = "apelido";
    private static final String KEY_DIFICULDADE = "dificuldade";
    private static final String KEY_MUDO = "mudo";
    private static final String KEY_VOLUME = "volume_musica";

    private final SharedPreferences prefs;

    public RecordeManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public int getRecorde() {
        return prefs.getInt(KEY_RECORDE, 0);
    }

    /** Salva a pontuação se ela superar o recorde atual. Retorna true se for novo recorde. */
    public boolean atualizarSeRecorde(int pontuacao) {
        if (pontuacao > getRecorde()) {
            prefs.edit().putInt(KEY_RECORDE, pontuacao).apply();
            return true;
        }
        return false;
    }

    public String getApelido() {
        return prefs.getString(KEY_APELIDO, "");
    }

    public void setApelido(String apelido) {
        prefs.edit().putString(KEY_APELIDO, apelido).apply();
    }

    public Dificuldade getDificuldade() {
        return Dificuldade.de(prefs.getString(KEY_DIFICULDADE, Dificuldade.NORMAL.name()));
    }

    public void setDificuldade(Dificuldade d) {
        prefs.edit().putString(KEY_DIFICULDADE, d.name()).apply();
    }

    /** Volume da música de fundo, de 0 a 100 (padrão 35). */
    public int getVolumeMusica() {
        return prefs.getInt(KEY_VOLUME, 35);
    }

    public void setVolumeMusica(int volume) {
        prefs.edit().putInt(KEY_VOLUME, volume).apply();
    }

    public boolean isMudo() {
        return prefs.getBoolean(KEY_MUDO, false);
    }

    public void setMudo(boolean mudo) {
        prefs.edit().putBoolean(KEY_MUDO, mudo).apply();
    }
}
