package com.aluno.reflexobomba;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.aluno.reflexobomba.databinding.ItemJogadaBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class JogadaAdapter extends RecyclerView.Adapter<JogadaAdapter.VH> {

    /** Clique em um item da lista (abre os detalhes da partida). */
    public interface OnJogadaClick {
        void onClick(Jogada jogada);
    }

    private final List<Jogada> itens = new ArrayList<>();
    private final OnJogadaClick listener;
    private boolean mostrarPosicao = false;

    public JogadaAdapter(OnJogadaClick listener) {
        this.listener = listener;
    }

    /**
     * Atualiza a lista e marca as 3 maiores pontuações entre os itens exibidos.
     * @param mostrarPosicao true no Top 10 (exibe 4º, 5º...), false nas recentes.
     */
    public void setItens(List<Jogada> novos, boolean mostrarPosicao) {
        this.mostrarPosicao = mostrarPosicao;
        itens.clear();
        itens.addAll(novos);

        for (Jogada j : itens) j.destaque = 0;
        List<Jogada> ordenadas = new ArrayList<>(itens);
        Collections.sort(ordenadas, new Comparator<Jogada>() {
            @Override
            public int compare(Jogada a, Jogada b) {
                return Integer.compare(b.pontuacao, a.pontuacao);
            }
        });
        for (int i = 0; i < Math.min(3, ordenadas.size()); i++) {
            ordenadas.get(i).destaque = i + 1;
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemJogadaBinding b = ItemJogadaBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Jogada j = itens.get(position);
        ItemJogadaBinding b = h.binding;

        b.tvJogador.setText(j.jogador);
        b.tvData.setText(formatarData(j.data) + "  •  " + j.duracao + "s");
        b.tvPontuacao.setText(String.valueOf(j.pontuacao));

        switch (j.destaque) {
            case 1:
                b.itemRoot.setBackgroundResource(R.drawable.bg_item_gold);
                b.tvMedalha.setText("🥇");
                break;
            case 2:
                b.itemRoot.setBackgroundResource(R.drawable.bg_item_silver);
                b.tvMedalha.setText("🥈");
                break;
            case 3:
                b.itemRoot.setBackgroundResource(R.drawable.bg_item_bronze);
                b.tvMedalha.setText("🥉");
                break;
            default:
                b.itemRoot.setBackgroundResource(R.drawable.bg_item);
                b.tvMedalha.setText(mostrarPosicao ? (position + 1) + "º" : "•");
        }
        b.tvMedalha.setTextSize(j.destaque == 0 && mostrarPosicao ? 16 : 24);

        b.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onClick(j);
        });
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    /** yyyy-MM-dd -> dd/MM/yyyy (se o formato for outro, mostra como veio). */
    public static String formatarData(String d) {
        if (d != null && d.length() >= 10 && d.charAt(4) == '-') {
            return d.substring(8, 10) + "/" + d.substring(5, 7) + "/" + d.substring(0, 4);
        }
        return d == null ? "" : d;
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemJogadaBinding binding;

        VH(@NonNull ItemJogadaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
