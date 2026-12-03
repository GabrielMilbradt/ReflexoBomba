package com.aluno.reflexobomba;

/** Níveis de dificuldade: mudam tempo, vidas, duração dos alvos, chance de bomba e pontuação. */
public enum Dificuldade {
    //            rótulo     tempo(ms) vidas fatorVida chanceBomba multiplicador
    FACIL("Fácil",   40000, 4, 1.30f, 0.20f, 1),
    NORMAL("Normal", 30000, 3, 1.00f, 0.30f, 2),
    DIFICIL("Difícil", 25000, 2, 0.75f, 0.40f, 3);

    public final String rotulo;
    public final int duracaoMs;
    public final int vidas;
    public final float fatorVida;
    public final float chanceBomba;
    public final int multiplicador;

    Dificuldade(String rotulo, int duracaoMs, int vidas, float fatorVida,
                float chanceBomba, int multiplicador) {
        this.rotulo = rotulo;
        this.duracaoMs = duracaoMs;
        this.vidas = vidas;
        this.fatorVida = fatorVida;
        this.chanceBomba = chanceBomba;
        this.multiplicador = multiplicador;
    }

    public static Dificuldade de(String nome) {
        try {
            return valueOf(nome);
        } catch (Exception e) {
            return NORMAL;
        }
    }
}
