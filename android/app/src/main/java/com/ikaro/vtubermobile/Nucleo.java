package com.ikaro.vtubermobile;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.MutableContextWrapper;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;

/** Guarda a página da sala fora da tela do app, pra ela continuar viva quando outro app abre. */
final class Nucleo {
    private static final String HOST = "ikaroqbtigov2-collab.github.io", PASTA = "/Vtuber-mobile/";
    static final String BASE = "https://" + HOST + PASTA;
    @SuppressLint("StaticFieldLeak") private static Nucleo eu;
    static Nucleo de(Context c) { if (eu == null) eu = new Nucleo(c.getApplicationContext()); return eu; }

    final Context app;
    final Handler h = new Handler(Looper.getMainLooper());
    final WindowManager wm;
    private MutableContextWrapper ctx;
    WebView web;
    private MainActivity tela;
    private boolean noCanto;
    boolean naSala, mudo, danca, semMic;
    String exp = "neutro";
    final Bolinha bolinha;
    /** Só existe enquanto um vídeo está sendo gravado. */
    volatile Gravador grava;
    volatile boolean comVideo;
    final Micro micro;

    private Nucleo(Context c) { app = c; wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE); bolinha = new Bolinha(this); cria(); micro = new Micro(this); }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void cria() {
        ctx = new MutableContextWrapper(app);
        web = new WebView(ctx);
        web.setBackgroundColor(0xFF0B1A1E);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setSupportZoom(false); s.setTextZoom(100);
        web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);
        web.addJavascriptInterface(new Ponte(), "Nativo");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return nosso(r.getUrl()) ? arquivo(r.getUrl()) : null; }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (nosso(r.getUrl())) return false;
                String e = r.getUrl().getScheme();
                if (r.isForMainFrame() && ("https".equals(e) || "http".equals(e))) try { app.startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception ignored) { }
                return true;
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                if (v != web) return true;
                tira(); micro.fecha(); v.destroy(); boolean estava = naSala; saiu(); cria(); abre(null);
                if (tela != null) tela.recreate();
                if (estava) Toast.makeText(app, "A sala fechou por falta de memória. Entre de novo.", Toast.LENGTH_LONG).show();
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                boolean som = false; for (String x : r.getResources()) som |= PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(x);
                if (!som || !nosso(r.getOrigin().buildUpon().path(PASTA).build())) { r.deny(); return; }
                // com a permissão já dada, dá pra pegar o microfone de volta mesmo com outro app na frente
                if (app.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) r.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                else if (tela != null) tela.pedeMic(r); else r.deny();
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) { return tela != null && tela.escolhe(cb, p); }
        });
        web.setDownloadListener((u, a, d, m, n) -> { if (nosso(Uri.parse(u))) baixa(Uri.parse(u)); });
    }

    static boolean nosso(Uri u) { return "https".equals(u.getScheme()) && HOST.equalsIgnoreCase(u.getHost()) && u.getPath() != null && (u.getPath() + "/").toLowerCase().startsWith(PASTA.toLowerCase()); }

    private static String caminho(Uri u) { String p = u.getPath(); p = p.length() <= PASTA.length() ? "" : p.substring(PASTA.length()); return p.isEmpty() ? "index.html" : p; }

    private static String tipo(String n) { return n.endsWith(".html") ? "text/html" : n.endsWith(".png") ? "image/png" : n.endsWith(".glb") || n.endsWith(".psd") ? "application/octet-stream" : "text/plain"; }

    /** O site vem dentro do APK: abre sem esperar a internet. */
    WebResourceResponse arquivo(Uri u) {
        String n = caminho(u);
        try {
            InputStream i = app.getAssets().open("www/" + n);
            HashMap<String, String> c = new HashMap<>(); c.put("Cache-Control", "no-cache");
            if (n.endsWith(".glb") || n.endsWith(".psd")) c.put("Content-Disposition", "attachment");
            return new WebResourceResponse(tipo(n), n.endsWith(".html") ? "utf-8" : null, 200, "OK", c, i);
        } catch (Exception e) { return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", new HashMap<>(), new ByteArrayInputStream(new byte[0])); }
    }

    private void baixa(Uri u) {
        String n = caminho(u), nome = n.substring(n.lastIndexOf('/') + 1);
        if (Build.VERSION.SDK_INT < 29) { app.startActivity(new Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
        try {
            ContentValues v = new ContentValues(); v.put(MediaStore.Downloads.DISPLAY_NAME, nome); v.put(MediaStore.Downloads.MIME_TYPE, tipo(nome)); v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri d = app.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            try (InputStream i = app.getAssets().open("www/" + n); OutputStream o = app.getContentResolver().openOutputStream(d)) { byte[] b = new byte[16384]; int k; while ((k = i.read(b)) > 0) o.write(b, 0, k); }
            Toast.makeText(app, nome + " salvo em Downloads", Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(app, "Não consegui salvar o arquivo.", Toast.LENGTH_LONG).show(); }
    }

    void abre(String u) { if (u == null) { if (web.getUrl() == null) web.loadUrl(BASE); return; } if (nosso(Uri.parse(u))) { web.loadUrl("about:blank"); web.loadUrl(u); web.postDelayed(web::clearHistory, 1500); } }

    void js(String c) { h.post(() -> { if (web != null) web.evaluateJavascript("window.sala&&" + c, null); }); }

    private void tira() {
        if (noCanto) { try { wm.removeViewImmediate(web); } catch (Exception ignored) { } noCanto = false; }
        else if (web.getParent() instanceof ViewGroup) ((ViewGroup) web.getParent()).removeView(web);
    }

    void naTela(MainActivity a, FrameLayout f) {
        tela = a; bolinha.some();
        if (web.getParent() != f) { tira(); ctx.setBaseContext(a); f.addView(web, new FrameLayout.LayoutParams(-1, -1)); }
        web.onResume(); js("sala.fundo(false)");
    }

    void saiuDaTela(MainActivity a, FrameLayout f) {
        if (tela != a) return;
        tela = null;
        if (!naSala && !comVideo) { if (a.isFinishing()) { tira(); ctx.setBaseContext(app); } return; }
        js("sala.fundo(true)");
        tira(); ctx.setBaseContext(app);
        // Uma janela de 2 pixels mantém a página ativa: sem isso o Android pausa a voz e a boca.
        if (Settings.canDrawOverlays(app)) {
          try {
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(2, 2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.START; p.alpha = .5f;
            wm.addView(web, p); noCanto = true; bolinha.mostra();
          } catch (Exception ignored) { }
        } else {
            Toast.makeText(app, "Pra voz não parar aqui fora, permita que o app apareça sobre outros apps.", Toast.LENGTH_LONG).show();
        }
        web.onResume(); web.resumeTimers();
    }

    void entrou() {
        naSala = true; mudo = false; danca = false; semMic = false;
        try { app.startForegroundService(new Intent(app, SalaService.class)); } catch (Exception e) { Toast.makeText(app, "O Android não deixou manter a sala ligada em segundo plano.", Toast.LENGTH_LONG).show(); }
        if (tela != null) tela.entrou();
    }

    void saiu() { naSala = false; app.stopService(new Intent(app, SalaService.class)); if (comVideo) return; bolinha.some(); if (noCanto) { tira(); } }

    @android.annotation.TargetApi(29) void gravar(int r, Intent d, String cfg) {
        comVideo = true;
        try { app.startForegroundService(new Intent(app, GravaService.class).putExtra("r", r).putExtra("d", d).putExtra("cfg", cfg)); }
        catch (Exception e) { acabouGravar(null, "O Android não deixou começar a gravação."); }
    }
    void comecouGravar(Gravador g) { grava = g; bolinha.atualiza(); js("sala.gravando(true)"); }
    void acabouGravar(Uri u, String msg) {
        grava = null; comVideo = false; bolinha.fecha(); bolinha.atualiza();
        js("sala.gravando(false," + org.json.JSONObject.quote(msg) + ")");
        if (tela == null) Toast.makeText(app, msg, Toast.LENGTH_LONG).show();
        if (!naSala && tela == null) { bolinha.some(); js("sala.solta()"); h.postDelayed(() -> { if (!naSala && !comVideo && tela == null && noCanto) tira(); }, 500); }
    }
    void paraGravar() { if (comVideo) app.startService(new Intent(app, GravaService.class).setAction(GravaService.PARAR)); }

    void abreApp() { app.startActivity(new Intent(app, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }

    void sair() { js("sala.sair()"); h.postDelayed(() -> { if (naSala) saiu(); }, 1500); }

    /** O que a página pode pedir ao app. */
    private final class Ponte {
        @JavascriptInterface public void entrou(String codigo) { h.post(Nucleo.this::entrou); }
        @JavascriptInterface public void microfone(boolean ok) { h.post(() -> { semMic = !ok; bolinha.atualiza(); }); }
        /** 1: algum app está recebendo silêncio; 0: ninguém; -1: o Android não informa. */
        @JavascriptInterface public int silenciado() {
            if (Build.VERSION.SDK_INT < 29) return -1;
            try { for (android.media.AudioRecordingConfiguration c : ((android.media.AudioManager) app.getSystemService(Context.AUDIO_SERVICE)).getActiveRecordingConfigurations()) if (c.isClientSilenced()) return 1; return 0; } catch (Exception e) { return -1; }
        }
        @JavascriptInterface public String mics() { return micro.lista(); }
        @JavascriptInterface public boolean abreMic(String t, boolean eco) { return micro.abre(t, eco); }
        @JavascriptInterface public void fechaMic() { micro.fecha(); }
        @JavascriptInterface public boolean podeGravar() { return Build.VERSION.SDK_INT >= 29; }
        @JavascriptInterface public boolean umApp() { return Build.VERSION.SDK_INT >= 34; }
        @JavascriptInterface public boolean gravando() { return grava != null; }
        @JavascriptInterface public void gravar(String cfg) { h.post(() -> { if (tela != null && !comVideo && Build.VERSION.SDK_INT >= 29) tela.pedeGravacao(cfg); }); }
        @JavascriptInterface public void parar() { h.post(Nucleo.this::paraGravar); }
        @JavascriptInterface public void voz(String s, int taxa) { Gravador g = grava; if (g != null) g.voz(s, taxa); }
        @JavascriptInterface public int versao() { return BuildConfig.VERSION_CODE; }
        @JavascriptInterface public void saiu() { h.post(Nucleo.this::saiu); }
        @JavascriptInterface public void estado(String e, boolean m, boolean d) { h.post(() -> { exp = e; mudo = m; danca = d; bolinha.atualiza(); }); }
        @JavascriptInterface public void copiar(String t) { h.post(() -> ((ClipboardManager) app.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Link", t))); }
        @JavascriptInterface public void compartilhar(String t) { h.post(() -> { if (tela != null) tela.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Convidar")); }); }
        @JavascriptInterface public void imersivo(boolean o) { h.post(() -> { if (tela != null) tela.imersivo(o); }); }
    }
}
