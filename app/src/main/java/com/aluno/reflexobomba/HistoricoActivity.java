package com.aluno.reflexobomba;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Histórico de Jogadas: 10 mais recentes e Top 10, alimentados pelo WebService. */
public class HistoricoActivity extends AppCompatActivity {

    private RecyclerView recycler;
    private JogadaAdapter adapter;
    private TextView tvStatus;
    private ProgressBar progress;
    private Button btnRecentes, btnTop;

    private boolean modoTop = false;
    private int requisicaoAtual = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historico);

        recycler = findViewById(R.id.recycler);
        tvStatus = findViewById(R.id.tvStatus);
        progress = findViewById(R.id.progress);
        btnRecentes = findViewById(R.id.btnRecentes);
        btnTop = findViewById(R.id.btnTop);
        Button btnAtualizar = findViewById(R.id.btnAtualizar);

        adapter = new JogadaAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        btnRecentes.setOnClickListener(v -> { modoTop = false; carregar(); });
        btnTop.setOnClickListener(v -> { modoTop = true; carregar(); });
        btnAtualizar.setOnClickListener(v -> carregar());

        carregar();
    }

    private void carregar() {
        final int id = ++requisicaoAtual;
        destacarBotao();
        tvStatus.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        adapter.setItens(new ArrayList<Jogada>(), modoTop);

        // Top 10 precisa de mais registros para poder ordenar; recentes usa só 10.
        int limite = modoTop ? 1000 : 10;
        final boolean top = modoTop;

        ApiClient.consultarPartidas(limite, new ApiClient.Callback<List<Jogada>>() {
            @Override
            public void onSuccess(List<Jogada> lista) {
                if (id != requisicaoAtual || isFinishing()) return; // resposta antiga
                progress.setVisibility(View.GONE);

                List<Jogada> resultado = new ArrayList<>(lista);
                if (top) {
                    Collections.sort(resultado, new Comparator<Jogada>() {
                        @Override
                        public int compare(Jogada a, Jogada b) {
                            int c = Integer.compare(b.pontuacao, a.pontuacao);
                            return c != 0 ? c : Integer.compare(b.id, a.id);
                        }
                    });
                } else {
                    Collections.sort(resultado, new Comparator<Jogada>() {
                        @Override
                        public int compare(Jogada a, Jogada b) {
                            return Integer.compare(b.id, a.id);
                        }
                    });
                }
                if (resultado.size() > 10) resultado = resultado.subList(0, 10);

                if (resultado.isEmpty()) {
                    mostrarStatus("Nenhuma partida registrada ainda.\nJogue uma partida e volte aqui!");
                } else {
                    adapter.setItens(resultado, top);
                    recycler.scheduleLayoutAnimation();   // itens entram deslizando
                }
            }

            @Override
            public void onError(String mensagem) {
                if (id != requisicaoAtual || isFinishing()) return;
                progress.setVisibility(View.GONE);
                mostrarStatus("Não foi possível consultar o WebService.\n"
                        + "Verifique a conexão e toque em ATUALIZAR.");
            }
        });
    }

    private void mostrarStatus(String texto) {
        tvStatus.setText(texto);
        tvStatus.setVisibility(View.VISIBLE);
    }

    private void destacarBotao() {
        btnRecentes.setBackgroundResource(modoTop ? R.drawable.bg_btn_secondary : R.drawable.bg_btn_primary);
        btnRecentes.setTextColor(getColor(modoTop ? R.color.accent : R.color.bg_top));
        btnTop.setBackgroundResource(modoTop ? R.drawable.bg_btn_primary : R.drawable.bg_btn_secondary);
        btnTop.setTextColor(getColor(modoTop ? R.color.bg_top : R.color.accent));
    }
}
