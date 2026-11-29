package com.aluno.reflexobomba;

import android.content.Context;
import android.content.SharedPreferences;

/** Persistência local (SharedPreferences): recorde e apelido do jogador. */
public class RecordeManager {
    private static final String PREFS = "reflexo_prefs";
    private static final String KEY_RECORDE = "recorde";
    private static final String KEY_APELIDO = "apelido";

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
}
