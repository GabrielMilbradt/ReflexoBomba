package com.aluno.reflexobomba;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.aluno.reflexobomba.databinding.ActivityDetalhesBinding;

/** Detalhes de uma partida, aberta pelo clique em um item do histórico. */
public class DetalhesActivity extends AppCompatActivity {

    // Chaves dos extras com o nome do pacote (boa prática da aula 7)
    public static final String EXTRA_JOGADOR = "com.aluno.reflexobomba.JOGADOR";
    public static final String EXTRA_DATA = "com.aluno.reflexobomba.DATA";
    public static final String EXTRA_PONTOS = "com.aluno.reflexobomba.PONTOS";
    public static final String EXTRA_DURACAO = "com.aluno.reflexobomba.DURACAO";
    public static final String EXTRA_DESTAQUE = "com.aluno.reflexobomba.DESTAQUE";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityDetalhesBinding binding = ActivityDetalhesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String jogador = getIntent().getStringExtra(EXTRA_JOGADOR);
        String data = getIntent().getStringExtra(EXTRA_DATA);
        int pontos = getIntent().getIntExtra(EXTRA_PONTOS, 0);
        int duracao = getIntent().getIntExtra(EXTRA_DURACAO, 0);
        int destaque = getIntent().getIntExtra(EXTRA_DESTAQUE, 0);

        binding.tvDetJogador.setText(jogador);
        binding.tvDetPontos.setText(String.valueOf(pontos));
        binding.tvDetData.setText("📅 " + JogadaAdapter.formatarData(data));
        binding.tvDetDuracao.setText("⏱ " + duracao + " segundos de partida");

        switch (destaque) {
            case 1:
                binding.tvDetMedalha.setText("🥇");
                binding.tvDetInfo.setText("Maior pontuação da lista!");
                break;
            case 2:
                binding.tvDetMedalha.setText("🥈");
                binding.tvDetInfo.setText("2ª maior pontuação da lista!");
                break;
            case 3:
                binding.tvDetMedalha.setText("🥉");
                binding.tvDetInfo.setText("3ª maior pontuação da lista!");
                break;
            default:
                binding.tvDetMedalha.setText("🎮");
                binding.tvDetInfo.setText("");
        }

        binding.btnVoltar.setOnClickListener(v -> finish());
    }
}
