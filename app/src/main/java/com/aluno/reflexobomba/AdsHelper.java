package com.aluno.reflexobomba;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.FrameLayout;

import com.google.android.libraries.ads.mobile.sdk.MobileAds;
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize;
import com.google.android.libraries.ads.mobile.sdk.banner.AdView;
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd;
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest;
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback;
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest;
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError;
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError;
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig;
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd;
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback;

/**
 * Google AdMob (aula 11) - usa SOMENTE os IDs de teste oficiais do Google.
 * Banner na tela inicial e intersticial ao voltar da partida para o menu.
 * Se o anúncio falhar ou estiver indisponível, o app segue normalmente.
 */
public class AdsHelper {

    private static final String TAG = "ReflexoAds";

    // IDs de TESTE (nunca clique em anúncios reais durante o desenvolvimento)
    private static final String APP_ID = "ca-app-pub-3940256099942544~3347511713";
    private static final String BANNER_ID = "ca-app-pub-3940256099942544/9214589741";
    private static final String INTERSTICIAL_ID = "ca-app-pub-3940256099942544/1033173712";

    private static boolean iniciado = false;
    private static boolean iniciando = false;
    private static InterstitialAd intersticial;

    /** Inicializa o SDK em segundo plano e avisa (na thread da interface) quando terminar. */
    public static void iniciar(final Activity activity, final Runnable aoIniciar) {
        if (iniciado) {
            activity.runOnUiThread(aoIniciar);
            return;
        }
        if (iniciando) return;
        iniciando = true;
        final Context app = activity.getApplicationContext();
        new Thread(() -> MobileAds.initialize(app,
                new InitializationConfig.Builder(APP_ID).build(),
                initializationStatus -> {
                    iniciado = true;
                    iniciando = false;
                    Log.d(TAG, "SDK de anúncios inicializado");
                    if (!activity.isFinishing()) activity.runOnUiThread(aoIniciar);
                })).start();
    }

    /** Banner adaptativo ancorado dentro do container (chamar após iniciar()). */
    public static void carregarBanner(Activity activity, FrameLayout container) {
        float densidade = activity.getResources().getDisplayMetrics().density;
        int larguraEmDp = (int) (container.getWidth() / densidade);
        if (larguraEmDp <= 0) return;
        AdSize tamanho = AdSize.getLargeAnchoredAdaptiveBannerAdSize(activity, larguraEmDp);

        AdView adView = new AdView(activity);
        container.addView(adView);

        BannerAdRequest request = new BannerAdRequest.Builder(BANNER_ID, tamanho).build();
        adView.loadAd(request, new AdLoadCallback<BannerAd>() {
            @Override
            public void onAdLoaded(BannerAd ad) {
                Log.d(TAG, "Banner carregado");
            }

            @Override
            public void onAdFailedToLoad(LoadAdError erro) {
                Log.w(TAG, "Banner indisponível: " + erro);
            }
        });
    }

    public static void carregarIntersticial() {
        if (!iniciado) return;
        AdRequest pedido = new AdRequest.Builder(INTERSTICIAL_ID).build();
        InterstitialAd.load(pedido, new AdLoadCallback<InterstitialAd>() {
            @Override
            public void onAdLoaded(InterstitialAd ad) {
                intersticial = ad;
                Log.d(TAG, "Intersticial carregado");
            }

            @Override
            public void onAdFailedToLoad(LoadAdError erro) {
                intersticial = null;
                Log.w(TAG, "Intersticial indisponível: " + erro);
            }
        });
    }

    /**
     * Mostra o intersticial (se estiver pronto) e executa "depois" quando o anúncio fechar.
     * Sem anúncio pronto ou com falha, executa "depois" na hora.
     */
    public static void mostrarIntersticial(Activity activity, final Runnable depois) {
        InterstitialAd ad = intersticial;
        intersticial = null;   // nunca reutilizar o mesmo anúncio
        if (ad == null) {
            depois.run();
            return;
        }
        ad.setAdEventCallback(new InterstitialAdEventCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                depois.run();
            }

            @Override
            public void onAdFailedToShowFullScreenContent(FullScreenContentError erro) {
                depois.run();
            }
        });
        ad.show(activity);
    }
}
