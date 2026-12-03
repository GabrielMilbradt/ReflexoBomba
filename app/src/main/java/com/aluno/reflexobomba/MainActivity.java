package com.aluno.reflexobomba;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Intent;
import android.os.Bundle;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView tvRecorde, tvSom, tvTitulo, tvEmoji;
    private EditText etApelido;
    private RadioButton rbFacil, rbNormal, rbDificil;
    private RecordeManager recordes;
    private ObjectAnimator animTitulo, animEmoji;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recordes = new RecordeManager(this);
        tvRecorde = findViewById(R.id.tvRecorde);
        tvSom = findViewById(R.id.tvSom);
        tvTitulo = findViewById(R.id.tvTitulo);
        tvEmoji = findViewById(R.id.tvEmoji);
        etApelido = findViewById(R.id.etApelido);
        rbFacil = findViewById(R.id.rbFacil);
        rbNormal = findViewById(R.id.rbNormal);
        rbDificil = findViewById(R.id.rbDificil);
        Button btnJogar = findViewById(R.id.btnJogar);
        Button btnHistorico = findViewById(R.id.btnHistorico);

        etApelido.setText(recordes.getApelido());

        // Restaura a dificuldade escolhida da última vez (SharedPreferences).
        switch (recordes.getDificuldade()) {
            case FACIL: rbFacil.setChecked(true); break;
            case DIFICIL: rbDificil.setChecked(true); break;
            default: rbNormal.setChecked(true);
        }

        atualizarTextoSom();
        tvSom.setOnClickListener(v -> {
            recordes.setMudo(!recordes.isMudo());
            atualizarTextoSom();
        });

        btnJogar.setOnClickListener(v -> {
            String apelido = etApelido.getText().toString().trim();
            if (apelido.isEmpty()) apelido = "Jogador";
            recordes.setApelido(apelido);

            Dificuldade dif = dificuldadeEscolhida();
            recordes.setDificuldade(dif);

            Intent i = new Intent(this, GameActivity.class);
            i.putExtra(GameActivity.EXTRA_APELIDO, apelido);
            i.putExtra(GameActivity.EXTRA_DIFICULDADE, dif.name());
            startActivity(i);
        });

        btnHistorico.setOnClickListener(v ->
                startActivity(new Intent(this, HistoricoActivity.class)));
    }

    private Dificuldade dificuldadeEscolhida() {
        if (rbFacil.isChecked()) return Dificuldade.FACIL;
        if (rbDificil.isChecked()) return Dificuldade.DIFICIL;
        return Dificuldade.NORMAL;
    }

    private void atualizarTextoSom() {
        tvSom.setText(recordes.isMudo() ? "🔇 Som desligado" : "🔊 Som ligado");
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Título "pulsando" e emoji balançando enquanto a tela está visível.
        animTitulo = ObjectAnimator.ofPropertyValuesHolder(tvTitulo,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.06f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1.06f));
        animTitulo.setDuration(900);
        animTitulo.setRepeatCount(ObjectAnimator.INFINITE);
        animTitulo.setRepeatMode(ObjectAnimator.REVERSE);
        animTitulo.setInterpolator(new AccelerateDecelerateInterpolator());
        animTitulo.start();

        animEmoji = ObjectAnimator.ofFloat(tvEmoji, "rotation", -8f, 8f);
        animEmoji.setDuration(700);
        animEmoji.setRepeatCount(ObjectAnimator.INFINITE);
        animEmoji.setRepeatMode(ObjectAnimator.REVERSE);
        animEmoji.setInterpolator(new AccelerateDecelerateInterpolator());
        animEmoji.start();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (animTitulo != null) animTitulo.cancel();
        if (animEmoji != null) animEmoji.cancel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Atualiza o recorde ao voltar de uma partida.
        tvRecorde.setText(String.valueOf(recordes.getRecorde()));
        atualizarTextoSom();
    }
}
