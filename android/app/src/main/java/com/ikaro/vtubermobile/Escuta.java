package com.ikaro.vtubermobile;

import android.annotation.SuppressLint;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.util.Base64;

/** Lê o microfone em pedaços de 40 ms e entrega pra página da sala. */
final class Escuta {
    private static final int HZ = 16000;
    private final Nucleo n;
    private volatile Thread fio;
    Escuta(Nucleo n) { this.n = n; }

    @SuppressLint("MissingPermission")
    synchronized boolean liga() {
        if (fio != null) return true;
        final AudioRecord r;
        try {
            int min = AudioRecord.getMinBufferSize(HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            r = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, HZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, HZ / 5 * 2));
            if (r.getState() != AudioRecord.STATE_INITIALIZED) { r.release(); return false; }
            r.startRecording();
        } catch (Exception e) { return false; }
        Thread t = new Thread(() -> {
            byte[] b = new byte[HZ / 25 * 2];
            while (fio == Thread.currentThread()) {
                int k = 0, x = 1;
                while (k < b.length && x > 0) { x = r.read(b, k, b.length - k); if (x > 0) k += x; }
                if (x < 0) break;
                String s = Base64.encodeToString(b, Base64.NO_WRAP);
                n.h.post(() -> { if (fio != null && n.web != null) n.web.evaluateJavascript("window.__pcm&&__pcm('" + s + "')", null); });
            }
            try { r.stop(); } catch (Exception ignored) { }
            r.release();
            synchronized (this) { if (fio == Thread.currentThread()) fio = null; }
        }, "escuta");
        t.setPriority(Thread.MAX_PRIORITY); fio = t; t.start();
        return true;
    }
    synchronized void desliga() { fio = null; }
}
