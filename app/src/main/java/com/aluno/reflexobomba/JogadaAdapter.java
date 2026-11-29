package com.aluno.reflexobomba;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class JogadaAdapter extends RecyclerView.Adapter<JogadaAdapter.VH> {

    private final List<Jogada> itens = new ArrayList<>();
    private boolean mostrarPosicao = false;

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
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_jogada, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Jogada j = itens.get(position);
        h.tvJogador.setText(j.jogador);
        h.tvData.setText(formatarData(j.data) + "  •  " + j.duracao + "s");
        h.tvPontuacao.setText(String.valueOf(j.pontuacao));

        switch (j.destaque) {
            case 1:
                h.root.setBackgroundResource(R.drawable.bg_item_gold);
                h.tvMedalha.setText("🥇");
                break;
            case 2:
                h.root.setBackgroundResource(R.drawable.bg_item_silver);
                h.tvMedalha.setText("🥈");
                break;
            case 3:
                h.root.setBackgroundResource(R.drawable.bg_item_bronze);
                h.tvMedalha.setText("🥉");
                break;
            default:
                h.root.setBackgroundResource(R.drawable.bg_item);
                h.tvMedalha.setText(mostrarPosicao ? (position + 1) + "º" : "•");
        }
        if (j.destaque == 0 && mostrarPosicao) h.tvMedalha.setTextSize(16);
        else h.tvMedalha.setTextSize(24);
    }

    @Override
    public int getItemCount() {
        return itens.size();
    }

    /** yyyy-MM-dd -> dd/MM/yyyy (se o formato for outro, mostra como veio). */
    private static String formatarData(String d) {
        if (d != null && d.length() >= 10 && d.charAt(4) == '-') {
            return d.substring(8, 10) + "/" + d.substring(5, 7) + "/" + d.substring(0, 4);
        }
        return d == null ? "" : d;
    }

    static class VH extends RecyclerView.ViewHolder {
        final View root;
        final TextView tvMedalha, tvJogador, tvData, tvPontuacao;

        VH(@NonNull View v) {
            super(v);
            root = v.findViewById(R.id.itemRoot);
            tvMedalha = v.findViewById(R.id.tvMedalha);
            tvJogador = v.findViewById(R.id.tvJogador);
            tvData = v.findViewById(R.id.tvData);
            tvPontuacao = v.findViewById(R.id.tvPontuacao);
        }
    }
}
