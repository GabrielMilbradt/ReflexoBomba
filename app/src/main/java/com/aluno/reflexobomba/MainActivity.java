package com.aluno.reflexobomba;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AnimationUtils;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.aluno.reflexobomba.databinding.ActivityMainBinding;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ReflexoMain";

    private ActivityMainBinding binding;
    private RecordeManager recordes;
    private ObjectAnimator animTitulo, animEmoji;

    // Resultado da câmera (aula 11): TakePicture devolve um Boolean, não a imagem.
    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), salva -> {
                if (salva) {
                    confirmarFoto();
                } else {
                    arquivoTemporario().delete();   // cancelou: mantém a foto anterior
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        recordes = new RecordeManager(this);
        binding.etApelido.setText(recordes.getApelido());

        // Restaura a dificuldade escolhida da última vez (SharedPreferences).
        switch (recordes.getDificuldade()) {
            case FACIL: binding.rbFacil.setChecked(true); break;
            case DIFICIL: binding.rbDificil.setChecked(true); break;
            default: binding.rbNormal.setChecked(true);
        }

        configurarVolume();
        atualizarTextoSom();
        carregarFotoPerfil();

        // Animação XML carregada com AnimationUtils (aula 7)
        binding.cardRecorde.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_in));

        binding.tvSom.setOnClickListener(v -> {
            recordes.setMudo(!recordes.isMudo());
            atualizarTextoSom();
        });

        binding.btnFoto.setOnClickListener(v -> abrirCamera());

        binding.btnJogar.setOnClickListener(v -> {
            String apelido = binding.etApelido.getText().toString().trim();
            if (apelido.isEmpty()) {
                // Validação com mensagem de erro (aula 3)
                binding.etApelido.setError("Digite seu apelido para jogar");
                binding.etApelido.requestFocus();
                return;
            }
            recordes.setApelido(apelido);

            Dificuldade dif = dificuldadeEscolhida();
            recordes.setDificuldade(dif);

            Intent i = new Intent(this, GameActivity.class);
            i.putExtra(GameActivity.EXTRA_APELIDO, apelido);
            i.putExtra(GameActivity.EXTRA_DIFICULDADE, dif.name());
            startActivity(i);
        });

        binding.btnHistorico.setOnClickListener(v ->
                startActivity(new Intent(this, HistoricoActivity.class)));

        // AdMob (aula 11): inicializa em segundo plano e depois carrega o banner de teste.
        binding.bannerContainer.post(() ->
                AdsHelper.iniciar(this, () ->
                        AdsHelper.carregarBanner(this, binding.bannerContainer)));
    }

    // ------------------------------------------------------------- dificuldade e volume

    private Dificuldade dificuldadeEscolhida() {
        if (binding.rbFacil.isChecked()) return Dificuldade.FACIL;
        if (binding.rbDificil.isChecked()) return Dificuldade.DIFICIL;
        return Dificuldade.NORMAL;
    }

    /** SeekBar (aula 3): volume da música de fundo, salvo em SharedPreferences. */
    private void configurarVolume() {
        int volume = recordes.getVolumeMusica();
        binding.seekVolume.setProgress(volume);
        binding.tvVolume.setText("VOLUME DA MÚSICA: " + volume + "%");

        binding.seekVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                binding.tvVolume.setText("VOLUME DA MÚSICA: " + progress + "%");
                if (fromUser) recordes.setVolumeMusica(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });
    }

    private void atualizarTextoSom() {
        binding.tvSom.setText(recordes.isMudo() ? "🔇 Som desligado" : "🔊 Som ligado");
    }

    // ------------------------------------------------------------------ foto de perfil

    private File pastaPerfil() {
        File pasta = new File(getFilesDir(), "perfil");   // armazenamento interno (aula 12)
        if (!pasta.isDirectory()) pasta.mkdirs();
        return pasta;
    }

    private File arquivoTemporario() {
        return new File(pastaPerfil(), "foto_tmp.jpg");
    }

    private File arquivoFoto() {
        return new File(pastaPerfil(), "foto_perfil.jpg");
    }

    private void abrirCamera() {
        try {
            File tmp = arquivoTemporario();
            if (!tmp.exists() && !tmp.createNewFile()) {
                throw new IOException("Não foi possível criar o arquivo da foto");
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", tmp);
            cameraLauncher.launch(uri);   // passa a Uri, não o caminho físico
        } catch (IOException | ActivityNotFoundException | IllegalArgumentException e) {
            Log.e(TAG, "Não foi possível abrir a câmera", e);
            Toast.makeText(this, "Câmera indisponível neste momento", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmarFoto() {
        File tmp = arquivoTemporario();
        File destino = arquivoFoto();
        if (destino.exists()) destino.delete();
        if (tmp.renameTo(destino)) {
            carregarFotoPerfil();
        } else {
            Toast.makeText(this, "Não foi possível salvar a foto", Toast.LENGTH_SHORT).show();
        }
    }

    /** Lê a foto reduzida (evita estourar a memória com fotos grandes) e corrige a rotação. */
    private void carregarFotoPerfil() {
        File foto = arquivoFoto();
        binding.imgPerfil.setClipToOutline(true);   // recorta no formato redondo do fundo
        if (!foto.exists()) {
            binding.imgPerfil.setImageResource(R.drawable.ic_perfil);
            return;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(foto.getAbsolutePath(), bounds);

            int amostra = 1;
            while (bounds.outWidth / (amostra * 2) >= 400) amostra *= 2;

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = amostra;
            Bitmap bmp = BitmapFactory.decodeFile(foto.getAbsolutePath(), opts);
            if (bmp == null) {
                binding.imgPerfil.setImageResource(R.drawable.ic_perfil);
                return;
            }

            int orientacao = new ExifInterface(foto.getAbsolutePath())
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int graus = 0;
            if (orientacao == ExifInterface.ORIENTATION_ROTATE_90) graus = 90;
            else if (orientacao == ExifInterface.ORIENTATION_ROTATE_180) graus = 180;
            else if (orientacao == ExifInterface.ORIENTATION_ROTATE_270) graus = 270;
            if (graus != 0) {
                Matrix m = new Matrix();
                m.postRotate(graus);
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            }
            binding.imgPerfil.setImageBitmap(bmp);
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Erro ao carregar a foto", e);
            binding.imgPerfil.setImageResource(R.drawable.ic_perfil);
        }
    }

    // ---------------------------------------------------------------------- ciclo de vida

    @Override
    protected void onStart() {
        super.onStart();
        // Título "pulsando" e emoji balançando enquanto a tela está visível.
        animTitulo = ObjectAnimator.ofPropertyValuesHolder(binding.tvTitulo,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.06f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1.06f));
        animTitulo.setDuration(900);
        animTitulo.setRepeatCount(ObjectAnimator.INFINITE);
        animTitulo.setRepeatMode(ObjectAnimator.REVERSE);
        animTitulo.setInterpolator(new AccelerateDecelerateInterpolator());
        animTitulo.start();

        animEmoji = ObjectAnimator.ofFloat(binding.tvEmoji, "rotation", -8f, 8f);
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
        binding.tvRecorde.setText(String.valueOf(recordes.getRecorde()));
        atualizarTextoSom();
    }
}
