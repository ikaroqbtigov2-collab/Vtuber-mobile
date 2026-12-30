package com.ikaro.vtubermobile;

import android.Manifest;
import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;
import org.json.JSONObject;

/** Mantém a gravação viva com outro app na frente e mostra o aviso com o botão de parar. */
@TargetApi(29)
public class GravaService extends Service {
    static final String PARAR = "parar";
    private Gravador g;
    private PowerManager.WakeLock cpu;

    @SuppressWarnings("deprecation")
    @SuppressLint("WakelockTimeout")
    @Override public int onStartCommand(Intent i, int f, int id) {
        if (i == null) { stopSelf(); return START_NOT_STICKY; }
        if (PARAR.equals(i.getAction())) { if (g != null) g.para(null); else stopSelf(); return START_NOT_STICKY; }
        if (g != null) return START_NOT_STICKY;
        Nucleo n = Nucleo.de(this);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("grava", "Gravação", NotificationManager.IMPORTANCE_LOW));
        PendingIntent abre = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent para = PendingIntent.getService(this, 2, new Intent(this, GravaService.class).setAction(PARAR), PendingIntent.FLAG_IMMUTABLE);
        Notification a = new Notification.Builder(this, "grava").setSmallIcon(R.drawable.ic_aviso).setContentTitle("Gravando vídeo").setUsesChronometer(true)
            .setContentIntent(abre).setOngoing(true).addAction(new Notification.Action.Builder(null, "Parar", para).build()).build();
        int tipo = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
        if (Build.VERSION.SDK_INT >= 30 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) tipo |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        try {
            startForeground(2, a, tipo);
            cpu = ((PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vtuber:grava"); cpu.acquire();
            MediaProjection mp = getSystemService(MediaProjectionManager.class).getMediaProjection(i.getIntExtra("r", 0), i.getParcelableExtra("d"));
            g = new Gravador(n, this, mp, new JSONObject(i.getStringExtra("cfg")));
            g.inicia(); n.comecouGravar(g);
        } catch (Exception e) {
            Log.e("GRAVA", "não começou", e);
            if (g != null) g.para("Não consegui começar a gravação."); else { n.acabouGravar(null, "Não consegui começar a gravação."); stopSelf(); }
        }
        return START_NOT_STICKY;
    }

    /** O vídeo já está na galeria (ou deu erro e u é nulo). */
    void fim(Uri u, String msg) {
        g = null;
        if (u != null) {
            PendingIntent ver = PendingIntent.getActivity(this, 3, new Intent(Intent.ACTION_VIEW).setDataAndType(u, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            getSystemService(NotificationManager.class).notify(3, new Notification.Builder(this, "grava").setSmallIcon(R.drawable.ic_aviso).setContentTitle("Vídeo salvo na galeria").setContentText("Toque pra assistir.").setContentIntent(ver).setAutoCancel(true).build());
        }
        Nucleo.de(this).acabouGravar(u, msg);
        stopForeground(true); stopSelf();
    }

    @Override public void onDestroy() { if (g != null) g.para(null); if (cpu != null && cpu.isHeld()) cpu.release(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }
}
