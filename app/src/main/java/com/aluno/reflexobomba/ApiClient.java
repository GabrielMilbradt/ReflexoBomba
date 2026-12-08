package com.aluno.reflexobomba;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cliente HTTP do WebService (JSON). Todas as chamadas rodam em thread de fundo
 * e devolvem o resultado na thread principal.
 *
 * Para acompanhar as chamadas: Logcat -> filtro "ReflexoAPI".
 */
public class ApiClient {

    public static final String TAG = "ReflexoAPI";
    public static final String BASE_URL =
            "https://ferdinandizdoom.com/trabalho_final/api/jogadas.php";

    /** Identifica as partidas deste jogo no WebService (campo opcional "grupo"). */
    public static final String GRUPO = "reflexo-bomba";

    public interface Callback<T> {
        void onSuccess(T resultado);
        void onError(String mensagem);
    }

    private static class HttpException extends IOException {
        HttpException(String msg) { super(msg); }
    }

    private static final ExecutorService EXEC = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // ------------------------------------------------------------------ POST

    /** POST: registra uma partida. */
    public static void registrarPartida(final String jogador, final int pontuacao,
                                        final int duracaoSegundos, final boolean novoRecorde,
                                        final Callback<Void> cb) {
        EXEC.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    try {
                        post(montarJson(jogador, pontuacao, duracaoSegundos, novoRecorde, true));
                    } catch (HttpException e) {
                        // Se o servidor recusar o campo extra "novo_recorde", tenta só com os campos básicos.
                        Log.w(TAG, "POST recusado (" + e.getMessage() + "). Tentando sem 'novo_recorde'.");
                        post(montarJson(jogador, pontuacao, duracaoSegundos, novoRecorde, false));
                    }
                    entregarSucesso(cb, null);
                } catch (Exception e) {
                    Log.e(TAG, "Falha no POST", e);
                    entregarErro(cb, e.getMessage());
                }
            }
        });
    }

    /** Data de hoje no formato do WebService (yyyy-MM-dd). */
    public static String hoje() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String montarJson(String jogador, int pontuacao, int duracao,
                                     boolean novoRecorde, boolean incluirRecorde) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("jogador", jogador);
        o.put("grupo", GRUPO);
        o.put("data", hoje());
        o.put("pontuacao", pontuacao);
        o.put("duracao", duracao);
        if (incluirRecorde) {
            o.put("novo_recorde", novoRecorde);
        }
        return o.toString();
    }

    private static void post(String json) throws IOException, JSONException {
        Log.d(TAG, "POST " + BASE_URL);
        Log.d(TAG, "POST body: " + json);
        String resposta = request("POST", BASE_URL, json);
        Log.d(TAG, "POST resposta: " + resposta);
        try {
            JSONObject r = new JSONObject(resposta);
            if (r.has("sucesso") && !r.optBoolean("sucesso", true)) {
                throw new HttpException("servidor retornou sucesso=false: " + resposta);
            }
        } catch (JSONException ignorado) {
            // Resposta sem JSON: o status HTTP 2xx já indica sucesso.
        }
    }

    // ------------------------------------------------------------------- GET

    /** GET: consulta as partidas do grupo deste jogo (mais recentes primeiro). */
    public static void consultarPartidas(final int limite, final Callback<List<Jogada>> cb) {
        EXEC.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String url = BASE_URL + "?grupo=" + URLEncoder.encode(GRUPO, "UTF-8")
                            + "&limite=" + limite;
                    Log.d(TAG, "GET " + url);
                    String resposta = request("GET", url, null);
                    Log.d(TAG, "GET resposta: " + resposta);
                    entregarSucesso(cb, parseJogadas(resposta));
                } catch (Exception e) {
                    Log.e(TAG, "Falha no GET", e);
                    entregarErro(cb, e.getMessage());
                }
            }
        });
    }

    private static List<Jogada> parseJogadas(String json) throws JSONException {
        JSONObject raiz = new JSONObject(json);
        if (!raiz.optBoolean("sucesso", true)) {
            throw new JSONException("servidor retornou sucesso=false");
        }
        JSONArray arr = raiz.optJSONArray("jogadas");
        List<Jogada> lista = new ArrayList<>();
        if (arr == null) return lista;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            Jogada j = new Jogada();
            j.id = o.optInt("id");
            j.jogador = o.optString("jogador", "?");
            j.grupo = o.isNull("grupo") ? "" : o.optString("grupo", "");
            j.data = o.optString("data", "");
            j.pontuacao = o.optInt("pontuacao");
            j.duracao = o.optInt("duracao");
            lista.add(j);
        }
        return lista;
    }

    // ------------------------------------------------------------------ HTTP

    private static String request(String metodo, String urlStr, String corpo) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        try {
            c.setRequestMethod(metodo);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("Accept", "application/json");
            if (corpo != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
                c.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream os = c.getOutputStream()) {
                    os.write(bytes);
                }
            }
            int codigo = c.getResponseCode();
            InputStream is = codigo >= 400 ? c.getErrorStream() : c.getInputStream();
            String texto = is == null ? "" : lerTudo(is);
            Log.d(TAG, metodo + " HTTP " + codigo);
            if (codigo < 200 || codigo >= 300) {
                throw new HttpException("HTTP " + codigo + " " + texto);
            }
            return texto;
        } finally {
            c.disconnect();
        }
    }

    private static String lerTudo(InputStream is) throws IOException {
        try (InputStream in = is; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    private static <T> void entregarSucesso(final Callback<T> cb, final T r) {
        MAIN.post(new Runnable() { @Override public void run() { cb.onSuccess(r); } });
    }

    private static <T> void entregarErro(final Callback<T> cb, final String msg) {
        MAIN.post(new Runnable() { @Override public void run() { cb.onError(msg); } });
    }
}
