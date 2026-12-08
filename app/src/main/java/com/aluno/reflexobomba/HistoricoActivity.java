package com.aluno.reflexobomba;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.aluno.reflexobomba.databinding.ActivityHistoricoBinding;

/**
 * Histórico de Jogadas. Os botões ficam na Activity e só o conteúdo central
 * (um Fragment com RecyclerView) é trocado com FragmentManager.replace() (aula 8).
 */
public class HistoricoActivity extends AppCompatActivity {

    private static final String KEY_TOP = "modoTop";

    private ActivityHistoricoBinding binding;
    private boolean modoTop = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoricoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnRecentes.setOnClickListener(v -> { modoTop = false; mostrarLista(); });
        binding.btnTop.setOnClickListener(v -> { modoTop = true; mostrarLista(); });
        binding.btnAtualizar.setOnClickListener(v -> mostrarLista());

        if (savedInstanceState == null) {
            mostrarLista();
        } else {
            // Após girar a tela o Android já restaura o Fragment; só refaz o destaque dos botões.
            modoTop = savedInstanceState.getBoolean(KEY_TOP, false);
            destacarBotao();
        }
    }

    private void mostrarLista() {
        destacarBotao();
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ListaJogadasFragment.novo(modoTop))
                .commit();
    }

    private void destacarBotao() {
        binding.btnRecentes.setBackgroundResource(
                modoTop ? R.drawable.bg_btn_secondary : R.drawable.bg_btn_primary);
        binding.btnRecentes.setTextColor(getColor(modoTop ? R.color.accent : R.color.bg_top));
        binding.btnTop.setBackgroundResource(
                modoTop ? R.drawable.bg_btn_primary : R.drawable.bg_btn_secondary);
        binding.btnTop.setTextColor(getColor(modoTop ? R.color.bg_top : R.color.accent));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_TOP, modoTop);
    }
}
