package com.ikaro.vtubermobile;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private static final int MIC = 1, ARQ = 2, GRAVA = 3;
    private FrameLayout caixa;
    private PermissionRequest pedido;
    private ValueCallback<Uri[]> arquivo;
    private boolean avisou;
    private String cfg;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        caixa = new FrameLayout(this);
        setContentView(caixa);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Nucleo.de(this).abre(link(getIntent()));
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); String u = link(i); if (u != null && !Nucleo.de(this).naSala && !Nucleo.de(this).comVideo) Nucleo.de(this).abre(u); }

    private static String link(Intent i) { return i != null && i.getData() != null ? i.getData().toString() : null; }

    @Override protected void onStart() { super.onStart(); Nucleo.de(this).naTela(this, caixa); }

    @Override protected void onStop() { super.onStop(); Nucleo.de(this).saiuDaTela(this, caixa); }

    @Override public void onBackPressed() {
        Nucleo n = Nucleo.de(this);
        // primeiro fecha o que estiver aberto na tela; só depois sai
        n.web.evaluateJavascript("!!(window.voltar&&voltar())", r -> {
            if ("true".equals(r)) return;
            if (n.naSala || n.comVideo) moveTaskToBack(true);
            else if (n.web.canGoBack()) n.web.goBack();
            else finish();
        });
    }

    void pedeMic(PermissionRequest r) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) { r.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE}); return; }
        if (pedido != null) pedido.deny();
        pedido = r;
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC);
    }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] g) {
        if (c != MIC || pedido == null) return;
        PermissionRequest r = pedido; pedido = null;
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) r.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE}); else r.deny();
    }

    boolean escolhe(ValueCallback<Uri[]> cb, WebChromeClient.FileChooserParams p) {
        if (arquivo != null) arquivo.onReceiveValue(null);
        arquivo = cb;
        String tipo = "*/*";
        for (String t : p.getAcceptTypes()) if (t.startsWith("image/")) tipo = "image/*";
        try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(tipo), ARQ); return true; }
        catch (Exception e) { arquivo = null; return false; }
    }

    @Override protected void onActivityResult(int c, int r, Intent d) {
        if (c == GRAVA) {
            if (r != RESULT_OK || d == null || cfg == null) return;
            boolean tela = cfg.contains("\"tela\":true"); Nucleo.de(this).gravar(r, d, cfg); cfg = null;
            // sai da frente pra pessoa abrir o jogo
            if (tela && Settings.canDrawOverlays(this)) { android.widget.Toast.makeText(this, "A gravação começa em alguns segundos. Abra o jogo.", android.widget.Toast.LENGTH_LONG).show(); getWindow().getDecorView().postDelayed(() -> { if (Nucleo.de(this).comVideo) moveTaskToBack(true); }, 900); }
            return;
        }
        if (c != ARQ || arquivo == null) return;
        arquivo.onReceiveValue(r == RESULT_OK && d != null && d.getData() != null ? new Uri[]{d.getData()} : null);
        arquivo = null;
    }

    /** Pede ao Android pra capturar a tela. Sem a bolinha a página dorme fora do app, então avisa antes. */
    @android.annotation.TargetApi(29) void pedeGravacao(String c) {
        Runnable vai = () -> { cfg = c; if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 9);
            try { startActivityForResult(getSystemService(android.media.projection.MediaProjectionManager.class).createScreenCaptureIntent(), GRAVA); } catch (Exception e) { android.widget.Toast.makeText(this, "Este celular não deixa gravar a tela.", android.widget.Toast.LENGTH_LONG).show(); } };
        if (Settings.canDrawOverlays(this)) {
            android.content.SharedPreferences p = getSharedPreferences("app", MODE_PRIVATE);
            if (Build.VERSION.SDK_INT < 34 || !c.contains("\"tela\":true") || p.getInt("dicaApp", 0) >= 2) { vai.run(); return; }
            new AlertDialog.Builder(this).setTitle("Escolha gravar um app só")
                .setMessage("Na próxima tela, escolha a opção de gravar um único app e depois toque no jogo.\n\nAssim a bolinha e o menu ficam na sua tela, mas não saem no vídeo. Se você escolher a tela inteira, a bolinha fica invisível pra você também.")
                .setPositiveButton("Entendi", (x, y) -> { p.edit().putInt("dicaApp", p.getInt("dicaApp", 0) + 1).apply(); vai.run(); }).setNegativeButton("Cancelar", null).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Ligar a bolinha")
            .setMessage("Permita que o VTuber Mobile apareça sobre outros apps. Sem isso, o boneco para de falar no vídeo quando você abre o jogo.\n\nDepois de permitir, volte e toque em Gravar de novo.")
            .setPositiveButton("Permitir", (x, y) -> { try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); } })
            .setNegativeButton("Gravar assim mesmo", (x, y) -> vai.run()).show();
    }

    /** Chamado quando a pessoa entra na sala. */
    void entrou() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 9);
        if (Settings.canDrawOverlays(this) || avisou) return;
        avisou = true;
        new AlertDialog.Builder(this).setTitle("Ligar a bolinha")
            .setMessage("Permita que o VTuber Mobile apareça sobre outros apps. Isso mostra a bolinha das expressões e mantém a sala ligada enquanto você usa o TikTok ou o PRISM.")
            .setPositiveButton("Permitir", (x, y) -> { try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } catch (Exception e) { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); } })
            .setNegativeButton("Agora não", null).show();
    }

    @SuppressWarnings("deprecation")
    void imersivo(boolean on) {
        getWindow().getDecorView().setSystemUiVisibility(on ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION : 0);
    }
}
