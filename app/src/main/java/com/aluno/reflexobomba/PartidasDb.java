package com.aluno.reflexobomba;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Banco SQLite local (aula 9): guarda uma cópia de cada partida jogada neste aparelho.
 * É usado como reserva quando o histórico não consegue ser consultado no WebService.
 */
public class PartidasDb extends SQLiteOpenHelper {

    private static final int VERSAO = 1;
    private static final String NOME_BD = "bd_reflexo";
    private static final String TABELA = "partidas";
    private static final String C_COD = "cod";
    private static final String C_JOGADOR = "jogador";
    private static final String C_DATA = "data";
    private static final String C_PONTOS = "pontuacao";
    private static final String C_DURACAO = "duracao";
    private static final String C_RECORDE = "novo_recorde";

    public PartidasDb(Context context) {
        super(context, NOME_BD, null, VERSAO);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABELA + " (" +
                C_COD + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                C_JOGADOR + " TEXT, " +
                C_DATA + " TEXT, " +
                C_PONTOS + " INTEGER, " +
                C_DURACAO + " INTEGER, " +
                C_RECORDE + " INTEGER)";
        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int velha, int nova) {
        db.execSQL("DROP TABLE IF EXISTS " + TABELA);
        onCreate(db);
    }

    // CREATE
    public void addPartida(String jogador, String data, int pontuacao,
                           int duracao, boolean novoRecorde) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(C_JOGADOR, jogador);
        values.put(C_DATA, data);
        values.put(C_PONTOS, pontuacao);
        values.put(C_DURACAO, duracao);
        values.put(C_RECORDE, novoRecorde ? 1 : 0);
        db.insert(TABELA, null, values);
        db.close();
    }

    // READ: as mais recentes primeiro
    public List<Jogada> listarRecentes(int limite) {
        return consultar(C_COD + " DESC", limite);
    }

    // READ: as maiores pontuações primeiro
    public List<Jogada> listarTop(int limite) {
        return consultar(C_PONTOS + " DESC, " + C_COD + " DESC", limite);
    }

    private List<Jogada> consultar(String ordem, int limite) {
        List<Jogada> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABELA,
                new String[]{C_COD, C_JOGADOR, C_DATA, C_PONTOS, C_DURACAO},
                null, null, null, null, ordem, String.valueOf(limite));
        if (c.moveToFirst()) {
            do {
                Jogada j = new Jogada();
                j.id = c.getInt(0);
                j.jogador = c.getString(1);
                j.grupo = "";
                j.data = c.getString(2);
                j.pontuacao = c.getInt(3);
                j.duracao = c.getInt(4);
                lista.add(j);
            } while (c.moveToNext());
        }
        c.close();
        db.close();
        return lista;
    }
}
