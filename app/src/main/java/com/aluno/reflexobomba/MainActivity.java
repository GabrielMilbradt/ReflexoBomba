package com.aluno.reflexobomba;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView tvRecorde;
    private EditText etApelido;
    private RecordeManager recordes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recordes = new RecordeManager(this);
        tvRecorde = findViewById(R.id.tvRecorde);
        etApelido = findViewById(R.id.etApelido);
        Button btnJogar = findViewById(R.id.btnJogar);
        Button btnHistorico = findViewById(R.id.btnHistorico);

        etApelido.setText(recordes.getApelido());

        btnJogar.setOnClickListener(v -> {
            String apelido = etApelido.getText().toString().trim();
            if (apelido.isEmpty()) apelido = "Jogador";
            recordes.setApelido(apelido);
            Intent i = new Intent(this, GameActivity.class);
            i.putExtra(GameActivity.EXTRA_APELIDO, apelido);
            startActivity(i);
        });

        btnHistorico.setOnClickListener(v ->
                startActivity(new Intent(this, HistoricoActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Atualiza o recorde ao voltar de uma partida.
        tvRecorde.setText(String.valueOf(recordes.getRecorde()));
    }
}
