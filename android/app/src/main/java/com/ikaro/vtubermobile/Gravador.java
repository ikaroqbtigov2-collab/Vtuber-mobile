package com.ikaro.vtubermobile;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Presentation;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.SurfaceTexture;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.AudioAttributes;
import android.media.Image;
import android.media.ImageReader;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.projection.MediaProjection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.Display;
import android.view.Surface;
import android.view.TextureView;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import org.json.JSONObject;

/**
 * Monta a cena numa tela virtual que ninguém vê: embaixo a captura do celular, em cima a página da cena (transparente).
 * O que aparece nessa tela virtual vai direto pro codificador de vídeo.
 */
@TargetApi(29)
final class Gravador {
    private static final int HZ = 48000, BLOCO = 960;
    private final Nucleo n; private final GravaService serv; private final MediaProjection mp; private final Handler h;
    private final int W, H; private final boolean voz, som, temTela; private final long criado = System.nanoTime();
    /** A captura é um quadrado fixo de lado M; a imagem do celular fica no meio dele, em cw x ch. Assim girar não refaz nada. */
    private int M; private float cw, ch; private boolean tamanhoVeio;
    private MediaCodec video, audio; private Surface entrada; private VirtualDisplay palcoVd, telaVd; private Surface telaS; private Palco palco;
    private Uri arq; private ParcelFileDescriptor fd; private Caixa caixa; private Thread tv, ta, ts; private volatile AudioRecord jogo;
    private final Anel aVoz = new Anel(1), aJogo = new Anel(2);
    private volatile boolean on, valendo; private boolean parando; long inicio;
    private volatile String falha; private volatile String aviso;

    Gravador(Nucleo n, GravaService s, MediaProjection mp, JSONObject c) {
        this.n = n; serv = s; this.mp = mp; h = n.h; W = par(c.optInt("w", 720)); H = par(c.optInt("h", 1280)); voz = c.optBoolean("voz", true); som = c.optBoolean("som", true); temTela = c.optBoolean("tela", true);
    }
    private static int par(int v) { return Math.max(2, v / 2 * 2); }

    private final MediaProjection.Callback cb = new MediaProjection.Callback() {
        @Override public void onStop() { para(null); }
        @Override public void onCapturedContentResize(int w, int hh) { tamanhoVeio = true; captura(w, hh); }
    };
    private final DisplayManager.DisplayListener giro = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int i) { } @Override public void onDisplayRemoved(int i) { }
        @Override public void onDisplayChanged(int i) { if (i == Display.DEFAULT_DISPLAY) { n.bolinha.encosta(); h.postDelayed(n.bolinha::encosta, 500); } if (i == Display.DEFAULT_DISPLAY && !tamanhoVeio) { Point p = telaReal(); captura(p.x, p.y); } }
    };
    @SuppressWarnings("deprecation") private Point telaReal() { Point p = new Point(); serv.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY).getRealSize(p); return p; }

    void inicia() throws Exception {
        mp.registerCallback(cb, h);
        // arquivo na galeria, escondido até terminar
        ContentValues v = new ContentValues();
        v.put(MediaStore.Video.Media.DISPLAY_NAME, "VTuber " + new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.ROOT).format(new Date()) + ".mp4");
        v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4"); v.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/VTuber Mobile"); v.put(MediaStore.Video.Media.IS_PENDING, 1);
        arq = serv.getContentResolver().insert(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
        if (arq == null) throw new IllegalStateException("sem arquivo");
        fd = serv.getContentResolver().openFileDescriptor(arq, "rw");
        boolean temSom = voz || som;
        caixa = new Caixa(new MediaMuxer(fd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4), temSom ? 2 : 1);

        MediaFormat f = MediaFormat.createVideoFormat("video/avc", W, H);
        f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        f.setInteger(MediaFormat.KEY_BIT_RATE, Math.min(W, H) > 720 ? 12_000_000 : 6_000_000); f.setInteger(MediaFormat.KEY_FRAME_RATE, 30); f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        f.setLong(MediaFormat.KEY_REPEAT_PREVIOUS_FRAME_AFTER, 100_000); f.setFloat(MediaFormat.KEY_MAX_FPS_TO_ENCODER, 30);
        video = MediaCodec.createEncoderByType("video/avc"); video.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); entrada = video.createInputSurface(); video.start();
        if (temSom) {
            MediaFormat a = MediaFormat.createAudioFormat("audio/mp4a-latm", HZ, 2);
            a.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); a.setInteger(MediaFormat.KEY_BIT_RATE, 160_000); a.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, BLOCO * 4 * 2);
            audio = MediaCodec.createEncoderByType("audio/mp4a-latm"); audio.configure(a, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); audio.start();
        }
        Point p = telaReal(); M = par(Math.min(Math.max(p.x, p.y), Math.max(W, H) * 5 / 4)); medida(p.x, p.y);
        palcoVd = serv.getSystemService(DisplayManager.class).createVirtualDisplay("vtuber-cena", W, H, Math.round(160f * Math.min(W, H) / 360), entrada, DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
        palco = new Palco(serv, palcoVd.getDisplay()); palco.show();
        serv.getSystemService(DisplayManager.class).registerDisplayListener(giro, h);
        on = true; inicio = System.nanoTime();
        tv = fio("video", () -> escoa(video, true)); if (som) abreJogo();
        h.postDelayed(this::prova, 1600);
        h.postDelayed(this::vale, 9000); // se a cena demorar demais, grava assim mesmo
    }

    /** A cena abriu: daqui pra frente vai pro arquivo. O que passou antes é jogado fora. */
    private void vale() {
        if (valendo || parando) return;
        if (provando) { h.postDelayed(this::vale, 200); return; }
        Bundle b = new Bundle(); b.putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0); try { video.setParameters(b); } catch (Exception ignored) { }
        inicio = System.nanoTime(); valendo = true; if (audio != null) ta = fio("mistura", this::mistura);
        n.bolinha.atualiza();
    }
    boolean valendo() { return valendo && !parando; }

    private final Runnable descongela = () -> { if (telaVd != null && !parando) telaVd.setSurface(telaS); };
    private boolean gelado;
    /** Segura a última imagem do celular no vídeo enquanto o painel está aberto. O boneco e o som continuam. */
    void congela(boolean sim) { h.removeCallbacks(descongela); if (sim && telaVd != null) { gelado = true; telaVd.setSurface(null); } else if (!sim && gelado) { gelado = false; h.postDelayed(descongela, 300); } }

    /* ---------- a bolinha sai no vídeo? ---------- */
    /** Verdadeiro quando a pessoa escolheu gravar um app só: aí a bolinha fica na tela dela e não entra no vídeo. */
    volatile boolean soApp; private boolean provando; private int semMarca;
    /** O Android não conta qual modo foi escolhido. Antes de valer, a bolinha mostra quatro cores e a gente olha se elas aparecem na captura. */
    private void prova() {
        if (parando || valendo || telaVd == null || Build.VERSION.SDK_INT < 34 || !temTela) { provando = false; return; }
        final int[] q = n.bolinha.prova(true);
        if (q == null) { if (System.nanoTime() - criado < 7_500_000_000L) h.postDelayed(this::prova, 300); return; }
        provando = true;
        final ImageReader ir = ImageReader.newInstance(M, M, PixelFormat.RGBA_8888, 3);
        h.postDelayed(() -> {
            if (parando || telaVd == null) { ir.close(); return; }
            telaVd.setSurface(ir.getSurface());
            h.postDelayed(() -> {
                int r = 0; try { r = olha(ir, q); } catch (Exception e) { Log.w("GRAVA", "prova", e); }
                Log.i("GRAVA", "bolinha na captura: " + (r > 0 ? "sim" : r < 0 ? "não" : "não deu pra ver"));
                if (telaVd != null && !parando) telaVd.setSurface(telaS); ir.close();
                semMarca = r < 0 ? semMarca + 1 : 0;
                if (r < 0 && semMarca < 2) { h.postDelayed(this::prova, 100); return; }
                soApp = semMarca >= 2; provando = false; n.bolinha.prova(false);
            }, 600);
        }, 200);
    }
    /** 1: as cores estão lá; -1: não estão; 0: a captura veio vazia. */
    private int olha(ImageReader ir, int[] q) {
        try (Image im = ir.acquireLatestImage()) {
            if (im == null) return 0;
            ByteBuffer b = im.getPlanes()[0].getBuffer(); int ps = im.getPlanes()[0].getPixelStride(), rs = im.getPlanes()[0].getRowStride(), certas = 0, claro = 0;
            Point t = telaReal(); float k = (float) M / Math.max(t.x, t.y), ox = (M - t.x * k) / 2, oy = (M - t.y * k) / 2;
            for (int c = 0; c < 4; c++) {
                int x = Math.round(ox + (q[0] + q[2] * (c % 2 == 0 ? .25f : .75f)) * k), y = Math.round(oy + (q[1] + q[3] * (c < 2 ? .25f : .75f)) * k), boa = 0;
                for (int dy = -2; dy <= 2; dy += 2) for (int dx = -2; dx <= 2; dx += 2) {
                    int a = Math.max(0, Math.min(M - 1, y + dy)) * rs + Math.max(0, Math.min(M - 1, x + dx)) * ps, cor = Bolinha.PROVA[c];
                    if (Math.abs((b.get(a) & 255) - Color.red(cor)) + Math.abs((b.get(a + 1) & 255) - Color.green(cor)) + Math.abs((b.get(a + 2) & 255) - Color.blue(cor)) < 150) boa++;
                }
                if (boa >= 5) certas++;
            }
            for (int y = 8; y < M; y += M / 40) for (int x = 8; x < M; x += M / 40) { int a = y * rs + x * ps; if ((b.get(a) & 255) + (b.get(a + 1) & 255) + (b.get(a + 2) & 255) > 40) claro++; }
            Log.i("GRAVA", "cores vistas: " + certas + " de 4");
            return certas >= 3 ? 1 : claro < 12 ? 0 : -1;
        }
    }

    private Thread fio(String nome, Runnable r) {
        Thread t = new Thread(() -> { try { r.run(); } catch (Throwable e) { Log.e("GRAVA", nome, e); if (on) { falha = e.getMessage(); h.post(() -> para(null)); } } }, "grava-" + nome);
        t.setPriority(Thread.MAX_PRIORITY); t.start(); return t;
    }

    /* ---------- imagem ---------- */
    private void medida(int w, int hh) { float k = (float) M / Math.max(w, hh); cw = w * k; ch = hh * k; }
    /** O celular girou, ou o app escolhido tem outro tamanho. */
    private void captura(int w, int hh) {
        if (w < 2 || hh < 2 || palco == null) return;
        medida(w, hh); palco.arruma(); palco.avisa();
    }

    private final class Palco extends Presentation {
        TextureView tela; WebView web; private float[] r = {0, 0, 0, 0};
        Palco(Context c, Display d) { super(c, d); }
        @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            getWindow().setLayout(-1, -1); setCancelable(false);
            FrameLayout f = new FrameLayout(getContext()); f.setBackgroundColor(Color.BLACK);
            tela = new TextureView(getContext()); tela.setPivotX(0); tela.setPivotY(0); tela.setAlpha(0);
            tela.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                @Override public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int hh) {
                    if (telaVd != null || parando) return;
                    try { telaS = new Surface(s); telaVd = mp.createVirtualDisplay("vtuber-tela", M, M, serv.getResources().getDisplayMetrics().densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, telaS, null, h); } catch (Exception e) { Log.e("GRAVA", "tela", e); falha = "a captura da tela não abriu"; para(null); }
                }
                @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int hh) { }
                @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
                @Override public void onSurfaceTextureUpdated(SurfaceTexture s) { }
            });
            f.addView(tela, new FrameLayout.LayoutParams(M, M));
            web = new WebView(getContext()); web.setBackgroundColor(Color.TRANSPARENT);
            web.getSettings().setJavaScriptEnabled(true); web.getSettings().setDomStorageEnabled(true); web.getSettings().setAllowFileAccess(false); web.getSettings().setAllowContentAccess(false); web.getSettings().setTextZoom(100);
            web.addJavascriptInterface(new Cena(), "Cena");
            web.setWebViewClient(new WebViewClient() {
                @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest q) { return Nucleo.nosso(q.getUrl()) ? n.arquivo(q.getUrl()) : null; }
                @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest q) { return true; }
                @Override public void onPageFinished(WebView v, String u) { avisa(); }
                @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { falha = "faltou memória"; para(null); return true; }
            });
            f.addView(web, new FrameLayout.LayoutParams(-1, -1)); setContentView(f);
            web.loadUrl(Nucleo.BASE + "?cena=1");
        }
        void avisa() { web.evaluateJavascript("window.__tela&&__tela(" + cw + "," + ch + ")", null); }
        void poe(float x, float y, float w, float hh) { r = new float[]{x, y, w, hh}; arruma(); }
        void arruma() { boolean v = r[2] > 0 && r[3] > 0; tela.setAlpha(v ? 1 : 0); if (!v) return; 
            // a mesma escala nos dois lados: enquanto a página não responde ao giro, corta em vez de esticar
            float s = Math.max((r[2] * W + 2) / cw, (r[3] * H + 2) / ch); tela.setScaleX(s); tela.setScaleY(s); tela.setTranslationX((r[0] + r[2] / 2) * W - M / 2f * s); tela.setTranslationY((r[1] + r[3] / 2) * H - M / 2f * s);
        }
    }
    private final class Cena {
        @JavascriptInterface public void pronta() { h.postDelayed(Gravador.this::vale, temTela ? Math.max(500, 4000 - (System.nanoTime() - criado) / 1_000_000) : 0); }
       @JavascriptInterface public void tela(float x, float y, float w, float hh) { h.post(() -> { if (palco != null) palco.poe(x, y, w, hh); }); }
    }

    /* ---------- som ---------- */
    /** Guarda um pouco de som pra os dois lados não precisarem andar no mesmo passo. */
    private static final class Anel {
        final int c; final float[] b; long w, r; boolean cheio;
        Anel(int canais) { c = canais; b = new float[HZ * canais]; }
        synchronized void poe(float[] s, int q) { for (int i = 0; i < q * c; i++) b[(int) ((w * c + i) % b.length)] = s[i]; w += q; if (w - r > HZ * 3 / 10) r = w - HZ / 10; }
        /** Soma um bloco na saída estéreo. Espera juntar 80 ms antes de começar, pra não picotar. */
        synchronized void soma(float[] o, int q) {
            if (!cheio && w - r >= HZ * 8 / 100) cheio = true;
            for (int i = 0; i < q && cheio; i++) { if (r >= w) { cheio = false; break; } int k = (int) (r * c % b.length); o[i * 2] += b[k]; o[i * 2 + 1] += b[k + c - 1]; r++; }
        }
    }
    private double fase; private float ultimo;
    /** Voz que vem da página: a mesma que mexe a boca. */
    void voz(String s, int taxa) {
        if (!on || !voz || taxa < 8000) return;
        byte[] d = Base64.decode(s, Base64.DEFAULT); int q = d.length / 2; double passo = (double) taxa / HZ; float[] o = new float[(int) (q / passo) + 2]; int k = 0;
        double p = fase; // posição entre a última amostra do bloco anterior (0) e as deste (1..q)
        while (p < q) { int i = (int) p; float a = i == 0 ? ultimo : am(d, i - 1), b = am(d, i); o[k++] = a + (b - a) * (float) (p - i); p += passo; }
        fase = p - q; ultimo = am(d, q - 1); aVoz.poe(o, k);
    }
    private static float am(byte[] d, int i) { return (short) ((d[i * 2] & 255) | d[i * 2 + 1] << 8) / 32768f; }

    @SuppressLint("MissingPermission")
    private void abreJogo() {
        ts = fio("jogo", () -> {
            for (int v = 0; v < 8 && on && jogo == null; v++) {
                AudioRecord r = null;
                try {
                    AudioPlaybackCaptureConfiguration c = new AudioPlaybackCaptureConfiguration.Builder(mp).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build();
                    r = new AudioRecord.Builder().setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(HZ).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()).setBufferSizeInBytes(HZ).setAudioPlaybackCaptureConfig(c).build();
                    r.startRecording(); if (r.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException("parado"); jogo = r;
                } catch (Exception e) { Log.w("GRAVA", "som do celular, tentativa " + v, e); if (r != null) r.release(); try { Thread.sleep(400); } catch (InterruptedException x) { return; } }
            }
            if (jogo == null) { if (on) aviso = "O som do celular não entrou na gravação."; return; }
            short[] s = new short[BLOCO * 2]; float[] f = new float[s.length];
            while (on) { int k = jogo.read(s, 0, s.length); if (k < 0) return; for (int i = 0; i < k; i++) f[i] = s[i] / 32768f; if (k > 0) aJogo.poe(f, k / 2); }
        });
    }

    private void mistura() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO);
        long feito = 0; float[] m = new float[BLOCO * 2];
        while (on) {
            long alvo = (System.nanoTime() - inicio) / 1000 * HZ / 1_000_000;
            if (feito + BLOCO > alvo) { try { Thread.sleep(6); } catch (InterruptedException e) { return; } escoa(audio, false); continue; }
            java.util.Arrays.fill(m, 0); aVoz.soma(m, BLOCO); aJogo.soma(m, BLOCO);
            int i = audio.dequeueInputBuffer(20_000); if (i < 0) { escoa(audio, false); continue; }
            ByteBuffer b = audio.getInputBuffer(i); b.clear(); b.order(java.nio.ByteOrder.nativeOrder());
            // acima de 0,8 arredonda em vez de estourar
            for (float x : m) { float a = Math.abs(x); if (a > .8f) x = Math.signum(x) * (.8f + .2f * (float) Math.tanh((a - .8f) / .2f)); b.putShort((short) (x * 32767)); }
            audio.queueInputBuffer(i, 0, BLOCO * 4, feito * 1_000_000 / HZ, 0); feito += BLOCO; escoa(audio, false);
        }
        int i = audio.dequeueInputBuffer(200_000); if (i >= 0) { audio.queueInputBuffer(i, 0, 0, feito * 1_000_000 / HZ, MediaCodec.BUFFER_FLAG_END_OF_STREAM); escoa(audio, true); }
    }

    /* ---------- arquivo ---------- */
    private static final class Caixa {
        private final MediaMuxer m; private final int total; private int faixas; private boolean on, fim; private final ArrayList<Object[]> espera = new ArrayList<>(); int quadros;
        Caixa(MediaMuxer m, int t) { this.m = m; total = t; }
        synchronized int junta(MediaFormat f) { int i = m.addTrack(f); if (++faixas == total) { m.start(); on = true; for (Object[] e : espera) m.writeSampleData((int) e[0], (ByteBuffer) e[1], (MediaCodec.BufferInfo) e[2]); espera.clear(); } return i; }
        synchronized void poe(int t, ByteBuffer b, MediaCodec.BufferInfo i) {
            if (fim) return;
            if (on) { m.writeSampleData(t, b, i); return; }
            ByteBuffer c = ByteBuffer.allocateDirect(i.size); b.position(i.offset); b.limit(i.offset + i.size); c.put(b); c.flip();
            MediaCodec.BufferInfo j = new MediaCodec.BufferInfo(); j.set(0, i.size, i.presentationTimeUs, i.flags); espera.add(new Object[]{t, c, j});
        }
        synchronized boolean fecha() { fim = true; boolean ok = false; try { if (on) { m.stop(); ok = quadros > 0; } } catch (Exception e) { Log.e("GRAVA", "fechar", e); } try { m.release(); } catch (Exception ignored) { } return ok; }
    }

    private int fv = -1, fa = -1; private long desvio = Long.MIN_VALUE, uv = -1; private boolean comecou;
    /** Passa o que o codificador já fez pro arquivo. */
    private void escoa(MediaCodec c, boolean ateOFim) {
        boolean v = c == video; MediaCodec.BufferInfo i = new MediaCodec.BufferInfo(); long fimEm = 0;
        while (true) {
            int k = c.dequeueOutputBuffer(i, ateOFim ? 50_000 : 0);
            if (k == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { int f = caixa.junta(c.getOutputFormat()); if (v) fv = f; else fa = f; continue; }
            if (!on) { if (fimEm == 0) fimEm = System.nanoTime() + 2_500_000_000L; else if (System.nanoTime() > fimEm) return; }
            if (k < 0) { if (!ateOFim) return; continue; }
            if (i.size > 0 && (i.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                if (v && !comecou) comecou = valendo && (i.flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0;
                if (v && comecou) {
                    long t = i.presentationTimeUs, agora = System.nanoTime() / 1000, zero = inicio / 1000;
                    if (desvio == Long.MIN_VALUE) desvio = Math.abs(agora - t) < 2_000_000 ? zero : t - (agora - zero); // alguns aparelhos usam outro relógio
                    t = Math.max(0, t - desvio); if (t <= uv) t = uv + 1; uv = t; i.presentationTimeUs = t; caixa.quadros++;
                }
                if (!v || comecou) caixa.poe(v ? fv : fa, c.getOutputBuffer(k), i);
            }
            c.releaseOutputBuffer(k, false);
            if ((i.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return;
        }
    }

    /** Fecha tudo e deixa o vídeo na galeria. */
    void para(String msg) {
        h.post(() -> {
            if (parando) return; parando = true; boolean gravou = on; on = false;
            try { serv.getSystemService(DisplayManager.class).unregisterDisplayListener(giro); } catch (Exception ignored) { }
            try { if (gravou) video.signalEndOfInputStream(); } catch (Exception ignored) { }
            new Thread(() -> {
                for (Thread t : new Thread[]{tv, ta, ts}) try { if (t != null) t.join(4000); } catch (InterruptedException ignored) { }
                boolean ok = caixa != null && caixa.fecha(); try { if (fd != null) fd.close(); } catch (Exception ignored) { }
                if (arq != null) try { if (ok) { ContentValues v = new ContentValues(); v.put(MediaStore.Video.Media.IS_PENDING, 0); serv.getContentResolver().update(arq, v, null, null); } else serv.getContentResolver().delete(arq, null, null); } catch (Exception e) { Log.e("GRAVA", "galeria", e); }
                for (MediaCodec c : new MediaCodec[]{video, audio}) try { if (c != null) { c.stop(); c.release(); } } catch (Exception ignored) { }
                try { if (jogo != null) { jogo.stop(); jogo.release(); } } catch (Exception ignored) { }
                h.post(() -> {
                    try { if (palco != null) { palco.web.destroy(); palco.dismiss(); palco = null; } } catch (Exception ignored) { }
                    if (telaVd != null) telaVd.release(); if (telaS != null) telaS.release(); if (palcoVd != null) palcoVd.release(); if (entrada != null) entrada.release();
                    mp.unregisterCallback(cb); try { mp.stop(); } catch (Exception ignored) { }
                    serv.fim(ok ? arq : null, msg != null ? msg : !ok ? "O vídeo não foi salvo" + (falha != null ? ": " + falha : "") + "." : falha != null ? "A gravação parou antes, mas o vídeo foi salvo na galeria." : "Vídeo salvo na galeria." + (Build.VERSION.SDK_INT >= 34 && temTela && !soApp ? " Pra ver a bolinha, grave um app só." : "") + (aviso != null ? " " + aviso : ""));
                });
            }, "grava-fim").start();
        });
    }
}
