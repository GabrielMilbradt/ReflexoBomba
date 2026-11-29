package com.aluno.reflexobomba;

/** Modelo de uma partida retornada pelo WebService. */
public class Jogada {
    public int id;
    public String jogador;
    public String grupo;
    public String data;      // yyyy-MM-dd
    public int pontuacao;
    public int duracao;      // segundos

    /** 0 = sem destaque, 1/2/3 = ouro/prata/bronze (definido pelo adapter). */
    public int destaque = 0;
}
