package com.aluno.reflexobomba;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.aluno.reflexobomba.databinding.FragmentListaJogadasBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Fragment que mostra a lista de partidas (aula 8). A HistoricoActivity troca entre
 * "10 recentes" e "Top 10" apenas substituindo este Fragment.
 *
 * Os dados vêm do WebService. Se a consulta falhar, mostra as partidas salvas
 * no SQLite deste aparelho, avisando o jogador.
 */
public class ListaJogadasFragment extends Fragment {

    private static final String ARG_TOP = "com.aluno.reflexobomba.ARG_TOP";

    private FragmentListaJogadasBinding binding;
    private JogadaAdapter adapter;
    private boolean top;
    private int requisicaoAtual = 0;

    public static ListaJogadasFragment novo(boolean top) {
        ListaJogadasFragment f = new ListaJogadasFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_TOP, top);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        top = getArguments() != null && getArguments().getBoolean(ARG_TOP, false);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentListaJogadasBinding.inflate(inflater, container, false);

        adapter = new JogadaAdapter(this::abrirDetalhes);
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);

        carregar();
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        requisicaoAtual++;   // ignora respostas que chegarem depois
        binding = null;
    }

    private void carregar() {
        final int id = ++requisicaoAtual;
        binding.tvAviso.setVisibility(View.GONE);
        binding.tvStatus.setVisibility(View.GONE);
        binding.progress.setVisibility(View.VISIBLE);

        // Top 10 precisa de mais registros para poder ordenar; recentes usa só 10.
        int limite = top ? 1000 : 10;

        ApiClient.consultarPartidas(limite, new ApiClient.Callback<List<Jogada>>() {
            @Override
            public void onSuccess(List<Jogada> lista) {
                if (id != requisicaoAtual || binding == null) return;   // resposta antiga
                binding.progress.setVisibility(View.GONE);

                List<Jogada> resultado = new ArrayList<>(lista);
                Collections.sort(resultado, new Comparator<Jogada>() {
                    @Override
                    public int compare(Jogada a, Jogada b) {
                        if (top) {
                            int c = Integer.compare(b.pontuacao, a.pontuacao);
                            if (c != 0) return c;
                        }
                        return Integer.compare(b.id, a.id);
                    }
                });
                if (resultado.size() > 10) resultado = resultado.subList(0, 10);

                if (resultado.isEmpty()) {
                    mostrarStatus("Nenhuma partida registrada ainda.\nJogue uma partida e volte aqui!");
                } else {
                    adapter.setItens(resultado, top);
                    binding.recycler.scheduleLayoutAnimation();   // itens entram deslizando
                }
            }

            @Override
            public void onError(String mensagem) {
                if (id != requisicaoAtual || binding == null) return;
                binding.progress.setVisibility(View.GONE);
                mostrarReservaLocal();
            }
        });
    }

    /** Falha no WebService: usa as partidas guardadas no SQLite deste aparelho. */
    private void mostrarReservaLocal() {
        PartidasDb db = new PartidasDb(requireContext());
        List<Jogada> local = top ? db.listarTop(10) : db.listarRecentes(10);

        if (local.isEmpty()) {
            mostrarStatus("Não foi possível consultar o WebService.\n"
                    + "Verifique a conexão e toque em ATUALIZAR.");
        } else {
            binding.tvAviso.setText("Não foi possível consultar o WebService.\n"
                    + "Mostrando as partidas salvas neste aparelho.");
            binding.tvAviso.setVisibility(View.VISIBLE);
            adapter.setItens(local, top);
            binding.recycler.scheduleLayoutAnimation();
        }
    }

    private void mostrarStatus(String texto) {
        binding.tvStatus.setText(texto);
        binding.tvStatus.setVisibility(View.VISIBLE);
    }

    /** Clique simples: abre a tela de detalhes passando os dados por Intent (aula 7). */
    private void abrirDetalhes(Jogada j) {
        Intent intent = new Intent(requireContext(), DetalhesActivity.class);
        intent.putExtra(DetalhesActivity.EXTRA_JOGADOR, j.jogador);
        intent.putExtra(DetalhesActivity.EXTRA_DATA, j.data);
        intent.putExtra(DetalhesActivity.EXTRA_PONTOS, j.pontuacao);
        intent.putExtra(DetalhesActivity.EXTRA_DURACAO, j.duracao);
        intent.putExtra(DetalhesActivity.EXTRA_DESTAQUE, j.destaque);
        startActivity(intent);
    }
}
