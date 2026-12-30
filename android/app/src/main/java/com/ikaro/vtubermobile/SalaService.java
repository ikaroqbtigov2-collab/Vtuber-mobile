package com.ikaro.vtubermobile;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** Serviço em primeiro plano: é ele que impede o Android de derrubar a chamada. */
public class SalaService extends Service {
    private static final String SAIR = "sair";
    private PowerManager.WakeLock cpu;
    private WifiManager.WifiLock wifi;

    @SuppressWarnings("deprecation")
    @SuppressLint("WakelockTimeout")
    @Override public int onStartCommand(Intent i, int f, int id) {
        if (i != null && SAIR.equals(i.getAction())) { Nucleo.de(this).sair(); return START_NOT_STICKY; }
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("sala", "Sala aberta", NotificationManager.IMPORTANCE_LOW));
        PendingIntent abre = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent sai = PendingIntent.getService(this, 1, new Intent(this, SalaService.class).setAction(SAIR), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "sala").setSmallIcon(R.drawable.ic_aviso).setContentTitle("Você está na sala").setContentText("Sua voz continua movendo o boneco.")
            .setContentIntent(abre).setOngoing(true).addAction(new Notification.Action.Builder(null, "Sair da sala", sai).build()).build();
        int tipo = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK;
        if (Build.VERSION.SDK_INT >= 30 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) tipo |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, tipo); else startForeground(1, n);
        if (cpu == null) {
            cpu = ((PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vtuber:sala"); cpu.acquire();
            wifi = ((WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "vtuber:sala"); wifi.acquire();
        }
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() { if (cpu != null) { cpu.release(); wifi.release(); cpu = null; } super.onDestroy(); }

    @Override public IBinder onBind(Intent i) { return null; }
}
