package com.ikaro.vtubermobile;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioRecordingConfiguration;
import android.media.MediaRecorder;
import android.util.Base64;
import android.util.Log;

/**
 * Lê o microfone e entrega pra página da sala em 16 kHz, a cada 40 ms.
 * Abre no mesmo formato do app da live: em formatos diferentes, muitos celulares só atendem um dos dois.
 */
final class Escuta {
    private final Nucleo n;
    private volatile Thread fio;
    private int taxa = 48000, canais = 1;
    Escuta(Nucleo n) { this.n = n; }

    /** Copia o formato de quem mais estiver gravando. Diz se mudou. */
    private boolean imita(int minhaSessao) {
        int t = taxa, c = canais;
        for (AudioRecordingConfiguration x : ((AudioManager) n.app.getSystemService(Context.AUDIO_SERVICE)).getActiveRecordingConfigurations()) {
            if (x.getClientAudioSessionId() == minhaSessao) continue;
            AudioFormat f = x.getFormat();
            if (f.getSampleRate() >= 8000 && f.getSampleRate() <= 96000) { t = f.getSampleRate(); c = f.getChannelCount() >= 2 ? 2 : 1; }
        }
        boolean m = t != taxa || c != canais; taxa = t; canais = c; return m;
    }

    @SuppressLint("MissingPermission")
    private AudioRecord abre() {
        for (int k = 0; k < 2; k++) {
            try {
                int ch = canais == 2 ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO, min = AudioRecord.getMinBufferSize(taxa, ch, AudioFormat.ENCODING_PCM_16BIT);
                AudioRecord r = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, taxa, ch, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, taxa * canais * 2 / 5));
                if (r.getState() == AudioRecord.STATE_INITIALIZED) { r.startRecording(); if (r.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) return r; }
                r.release();
            } catch (Exception ignored) { }
            taxa = 48000; canais = 1;
        }
        return null;
    }

    synchronized boolean liga() {
        if (fio != null) return true;
        imita(-1);
        final AudioRecord primeiro = abre();
        if (primeiro == null) return false;
        Thread t = new Thread(() -> le(primeiro), "escuta");
        t.setPriority(Thread.MAX_PRIORITY); fio = t; t.start();
        return true;
    }

    private void le(AudioRecord r) {
        byte[] fora = new byte[1280]; int nf = 0, volta = 0; double pos = 0, soma = 0; int qs = 0;
        while (r != null && fio == Thread.currentThread()) {
            short[] b = new short[taxa / 50 * canais]; int k = r.read(b, 0, b.length);
            if (k < 0) { r.release(); r = abre(); continue; }
            int pico = 0;
            // média das amostras até completar uma de 16 kHz
            for (int i = 0; i + canais <= k; i += canais) {
                int v = canais == 2 ? (b[i] + b[i + 1]) / 2 : b[i]; pico = Math.max(pico, Math.abs(v)); soma += v; qs++; pos += 16000.0 / taxa;
                while (pos >= 1) {
                    pos -= 1; if (qs > 0) { ultimo = (int) (soma / qs); soma = 0; qs = 0; }
                    fora[nf++] = (byte) ultimo; fora[nf++] = (byte) (ultimo >> 8);
                    if (nf == fora.length) { nf = 0; String s = Base64.encodeToString(fora, Base64.NO_WRAP); n.h.post(() -> { if (fio != null && n.web != null) n.web.evaluateJavascript("window.__pcm&&__pcm('" + s + "')", null); }); }
                }
            }
            if (++volta % 25 == 0) {
                if (Log.isLoggable("ESCUTA", Log.DEBUG)) Log.d("ESCUTA", "pico " + pico + " " + taxa + "x" + canais);
                // o app da live abriu depois, em outro formato: reabre igual ao dele
                if (imita(r.getAudioSessionId())) { try { r.stop(); } catch (Exception ignored) { } r.release(); r = abre(); }
            }
        }
        if (r != null) { try { r.stop(); } catch (Exception ignored) { } r.release(); }
        synchronized (this) { if (fio == Thread.currentThread()) fio = null; }
    }
    private int ultimo;

    synchronized void desliga() { fio = null; }
}
