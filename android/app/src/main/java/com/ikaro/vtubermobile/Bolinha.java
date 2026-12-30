package com.ikaro.vtubermobile;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;

/** A bolinha que fica por cima dos outros apps e abre o painel de expressões. */
final class Bolinha {
    private static final int TINTA = 0xFF15101C, AMARELO = 0xFFFFD84A;
    private static final String[][] EXP = {{"neutro", "Neutro"}, {"feliz", "Feliz"}, {"rindo", "Rindo"}, {"bravo", "Bravo"}, {"triste", "Triste"}, {"surpreso", "Surpreso"}, {"tedio", "Tédio"}, {"pisca", "Piscadinha"}};
    private final Nucleo n; private final Context c; private final float d;
    private FrameLayout bola; private LinearLayout painel; private TextView mudo, danca; private final ArrayList<Carinha> caras = new ArrayList<>();
    private WindowManager.LayoutParams pb, pp;
    private int gx = -1, gy;
    private boolean dir = true; private float alt = 1 / 3f; // de que lado e em que altura da tela ela fica

    Bolinha(Nucleo n) { this.n = n; c = n.app; d = c.getResources().getDisplayMetrics().density; }
    private int dp(float v) { return Math.round(v * d); }

    private GradientDrawable caixa(int cor, float raio) { GradientDrawable g = new GradientDrawable(); g.setColor(cor); g.setCornerRadius(raio * d); g.setStroke(dp(2.5f), TINTA); return g; }

    private WindowManager.LayoutParams janela(int w, int h) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START; return p;
    }

    @SuppressWarnings("deprecation") private Point tela() { Point p = new Point(); c.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealSize(p); return p; }

    @SuppressLint("ClickableViewAccessibility")
    void mostra() {
        if (bola != null) return;
        int t = dp(58);
        bola = new FrameLayout(c); bola.setContentDescription("Abrir expressões do VTuber");
        ImageView im = new ImageView(c); im.setImageResource(R.drawable.bolinha); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setBackgroundColor(0xFFFFB84D); im.setClipToOutline(true);
        im.setOutlineProvider(new ViewOutlineProvider() { @Override public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); } });
        bola.addView(im, new FrameLayout.LayoutParams(-1, -1));
        Point s = tela(); if (gx < 0) { gx = s.x - t; gy = s.y / 3; }
        pb = janela(t, t); pb.x = Math.min(gx, s.x - t); pb.y = Math.min(gy, s.y - t);
        final int folga = ViewConfiguration.get(c).getScaledTouchSlop();
        bola.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0; int px, py; boolean mexeu;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); y0 = e.getRawY(); px = pb.x; py = pb.y; mexeu = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        if (oculta()) return true;
                        float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                        if (!mexeu && Math.hypot(dx, dy) < folga) return true;
                        mexeu = true; fecha(); Point s = tela();
                        pb.x = Math.max(0, Math.min(s.x - bola.getWidth(), px + (int) dx)); pb.y = Math.max(0, Math.min(s.y - bola.getHeight(), py + (int) dy)); n.wm.updateViewLayout(bola, pb); return true;
                    case MotionEvent.ACTION_UP:
                        if (!mexeu) { v.performClick(); return true; }
                        Point z = tela(); pb.x = pb.x + bola.getWidth() / 2 < z.x / 2 ? 0 : z.x - bola.getWidth(); gx = pb.x; gy = pb.y; marca(); n.wm.updateViewLayout(bola, pb); return true;
                    default: return false;
                }
            }
        });
        bola.setOnClickListener(v -> { if (painel != null) fecha(); else if (oculta()) { n.grava.congela(true); v.postDelayed(() -> { if (bola != null && painel == null) abre(); }, 90); } else abre(); });
        n.wm.addView(bola, pb); marca(); atualiza();
    }

    private void marca() { Point s = tela(); dir = pb.x + pb.width / 2 > s.x / 2; alt = pb.y / (float) Math.max(1, s.y); }
    /** Volta pra borda quando o celular gira. */
    void encosta() {
        if (bola == null) return;
        Point s = tela(); int x = dir ? s.x - pb.width : 0, y = Math.max(0, Math.min(s.y - pb.height, Math.round(alt * s.y)));
        if (x == pb.x && y == pb.y) return;
        fecha(); pb.x = x; pb.y = y; gx = x; gy = y; try { n.wm.updateViewLayout(bola, pb); } catch (Exception ignored) { }
    }

    static final int[] PROVA = {0xFFFF00C8, 0xFF00E05A, 0xFF00B4FF, 0xFFFFE000};
    /** Mostra as quatro cores do teste e diz onde a bolinha está na tela; nulo se ela não está aparecendo. */
    int[] prova(boolean on) {
        if (bola == null || !bola.isAttachedToWindow() || bola.getWidth() == 0) return null;
        if (!on) { atualiza(); return null; }
        fecha();
        bola.setForeground(new android.graphics.drawable.Drawable() {
            private final Paint p = new Paint();
            @Override public void draw(Canvas k) { float w = getBounds().width() / 2f, h = getBounds().height() / 2f; for (int i = 0; i < 4; i++) { p.setColor(PROVA[i]); k.drawRect(i % 2 * w, i / 2 * h, i % 2 * w + w, i / 2 * h + h, p); } }
            @Override public void setAlpha(int a) { } @Override public void setColorFilter(android.graphics.ColorFilter f) { } @Override public int getOpacity() { return PixelFormat.OPAQUE; }
        });
        int[] o = new int[2]; bola.getLocationOnScreen(o); return new int[]{o[0], o[1], bola.getWidth(), bola.getHeight()};
    }

    void some() { fecha(); if (bola != null) { try { n.wm.removeViewImmediate(bola); } catch (Exception ignored) { } bola = null; } }

    /** Gravando: a bolinha não aparece no vídeo, mas a borda onde ela estava continua abrindo o painel. */
    private boolean oculta() { Gravador g = n.grava; return g != null && g.valendo() && !g.soApp; }
    private void faz(String js) { n.js(js); if (oculta() && painel != null) painel.postDelayed(this::fecha, 120); }

    void fecha() { if (painel != null) { if (n.grava != null) n.grava.congela(false); try { n.wm.removeViewImmediate(painel); } catch (Exception ignored) { } painel = null; mudo = danca = null; caras.clear(); } }

    private TextView botao(String t, View.OnClickListener f) {
        TextView b = new TextView(c); b.setText(t); b.setTextColor(TINTA); b.setTextSize(14); b.setTypeface(Typeface.DEFAULT_BOLD); b.setGravity(Gravity.CENTER); b.setBackground(caixa(Color.WHITE, 11)); b.setOnClickListener(f); return b;
    }

    private LinearLayout linha(View... v) { LinearLayout l = new LinearLayout(c); for (View x : v) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), 1); p.setMargins(dp(3), dp(3), dp(3), dp(3)); l.addView(x, p); } return l; }

    @SuppressLint("ClickableViewAccessibility")
    private void abre() {
        painel = new LinearLayout(c); painel.setOrientation(LinearLayout.VERTICAL); painel.setPadding(dp(9), dp(9), dp(9), dp(9)); painel.setBackground(caixa(Color.WHITE, 18));
        for (int r = 0; r < 2; r++) {
            LinearLayout l = new LinearLayout(c);
            for (int k = r * 4; k < r * 4 + 4; k++) { final String id = EXP[k][0]; Carinha x = new Carinha(c, id); x.setContentDescription(EXP[k][1]); x.setOnClickListener(v -> { n.exp = id; atualiza(); faz("sala.exp('" + id + "')"); });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(58), 1); p.setMargins(dp(3), dp(3), dp(3), dp(3)); l.addView(x, p); caras.add(x); }
            painel.addView(l);
        }
        danca = botao("Dançar", v -> faz("sala.dancar()")); mudo = botao("Mutar", v -> faz("sala.mutar()"));
        painel.addView(linha(botao("Acenar", v -> faz("sala.acenar()")), danca, mudo));
        boolean g = n.comVideo;
        if (g) {
            painel.addView(linha(botao("Cena 1", v -> faz("sala.cena(0)")), botao("Cena 2", v -> faz("sala.cena(1)")), botao("Cena 3", v -> faz("sala.cena(2)"))));
            TextView p = botao("Parar gravação", v -> { fecha(); n.paraGravar(); }); p.setBackground(caixa(0xFFD93025, 11)); p.setTextColor(Color.WHITE); painel.addView(linha(p));
        }
        if (g && !n.naSala) painel.addView(linha(botao("Abrir o app", v -> { fecha(); n.abreApp(); }))); else
        painel.addView(linha(botao("Abrir sala", v -> { fecha(); n.abreApp(); }), botao("Sair", v -> { fecha(); n.sair(); })));
        painel.setOnTouchListener((v, e) -> { if (e.getActionMasked() == MotionEvent.ACTION_OUTSIDE) { v.post(this::fecha); return true; } return false; });
        Point s = tela(); int w = Math.min(dp(286), s.x - dp(16)), h = dp(g ? 354 : 250);
        pp = janela(w, WindowManager.LayoutParams.WRAP_CONTENT);
        boolean direita = pb.x > s.x / 2; int lado = pb.x + (direita ? -w - dp(6) : bola.getWidth() + dp(6)), y = pb.y - dp(20);
        if (lado < 0 || lado + w > s.x) { lado = Math.max(0, (s.x - w) / 2); y = pb.y + bola.getHeight() + dp(6); if (y + h > s.y) y = pb.y - h - dp(6); }
        pp.x = lado; pp.y = Math.max(0, Math.min(s.y - h, y));
        n.wm.addView(painel, pp); atualiza();
    }

    void atualiza() {
        for (Carinha x : caras) x.liga(x.id.equals(n.exp));
        if (mudo != null) { mudo.setText(n.semMic ? "Sem mic" : n.mudo ? "Mudo" : "Mutar"); mudo.setBackground(caixa(n.semMic ? 0xFFFF9D5C : n.mudo ? AMARELO : Color.WHITE, 11)); }
        if (danca != null) danca.setBackground(caixa(n.danca ? AMARELO : Color.WHITE, 11));
        if (bola != null) {
            boolean o = oculta(); int w = dp(o ? 28 : 58); bola.getChildAt(0).setVisibility(o ? View.INVISIBLE : View.VISIBLE);
            if (pb.width != w) { pb.width = w; pb.x = dir ? tela().x - w : 0; try { n.wm.updateViewLayout(bola, pb); } catch (Exception ignored) { } }
            if (o) { bola.setForeground(null); return; }
        }
        if (bola != null) { GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setStroke(dp(3), n.comVideo ? 0xFFFF2D20 : n.semMic ? 0xFFFF7A1A : n.mudo ? 0xFFD93025 : TINTA); bola.setForeground(g); }
    }

    /** Desenha a carinha de cada expressão. */
    @SuppressLint("ViewConstructor")
    private final class Carinha extends View {
        final String id; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path t = new Path();
        Carinha(Context c, String id) { super(c); this.id = id; p.setColor(TINTA); p.setStrokeCap(Paint.Cap.ROUND); liga(false); }
        void liga(boolean o) { setBackground(caixa(o ? AMARELO : Color.WHITE, 12)); }
        private void linha(Canvas k, float x1, float y1, float x2, float y2) { k.drawLine(x1, y1, x2, y2, p); }
        @Override protected void onDraw(Canvas k) {
            super.onDraw(k);
            float s = Math.min(getWidth(), getHeight()) / 40f; k.save(); k.translate((getWidth() - 40 * s) / 2, (getHeight() - 40 * s) / 2); k.scale(s, s); p.setStrokeWidth(2.4f);
            float curva = 2; boolean aberta = false; float l = 8;
            switch (id) { case "feliz": curva = 8; l = 10; break; case "rindo": curva = 7; l = 11; aberta = true; break; case "bravo": case "triste": curva = -7; break; case "surpreso": aberta = true; l = 5; curva = 0; break; case "tedio": curva = -1; break; case "pisca": curva = 8; l = 10; break; default: }
            for (int i = 0; i < 2; i++) { float x = i == 0 ? 13 : 27; p.setStyle(Paint.Style.STROKE);
                if (id.equals("rindo")) { t.reset(); t.moveTo(x - 4, 17); t.quadTo(x, 10, x + 4, 17); k.drawPath(t, p); }
                else if (id.equals("tedio") || id.equals("pisca") && i == 0) linha(k, x - 3, 16, x + 3, 16);
                else { p.setStyle(Paint.Style.FILL); k.drawCircle(x, 16, id.equals("surpreso") ? 4 : 2.9f, p); }
                p.setStyle(Paint.Style.STROKE); float m = i == 0 ? 1 : -1;
                if (id.equals("bravo")) linha(k, x - 4 * m, 7, x + 4 * m, 11); if (id.equals("triste")) linha(k, x - 4 * m, 11, x + 4 * m, 7); }
            float y = 27; t.reset();
            if (id.equals("surpreso")) { p.setStyle(Paint.Style.FILL); k.drawOval(16, 23, 24, 34, p); }
            else { t.moveTo(20 - l, y - curva / 3); t.quadTo(20, y + curva, 20 + l, y - curva / 3); if (aberta) { t.quadTo(20, y + 20, 20 - l, y - curva / 3); t.close(); p.setStyle(Paint.Style.FILL); } else p.setStyle(Paint.Style.STROKE); k.drawPath(t, p); }
            k.restore();
        }
    }
}
