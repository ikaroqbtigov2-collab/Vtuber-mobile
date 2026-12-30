package com.ikaro.vtubermobile;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.AutomaticGainControl;
import android.os.Build;
import android.util.Base64;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;

/** Lê o microfone que a pessoa escolheu (celular, fone com fio, USB ou Bluetooth) e entrega pra página. */
final class Micro {
    private final Nucleo n; private final AudioManager am;
    private volatile Thread fio; private boolean comBt;

    Micro(Nucleo n) {
        this.n = n; am = (AudioManager) n.app.getSystemService(Context.AUDIO_SERVICE);
        am.registerAudioDeviceCallback(new AudioDeviceCallback() {
            @Override public void onAudioDevicesAdded(AudioDeviceInfo[] d) { n.js("sala.mics()"); }
            @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] d) { n.js("sala.mics()"); }
        }, n.h);
    }

    private static String tipo(AudioDeviceInfo d) {
        switch (d.getType()) {
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: return "cel";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return "fio";
            case AudioDeviceInfo.TYPE_USB_HEADSET: case AudioDeviceInfo.TYPE_USB_DEVICE: return "usb";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: case 26 /* BLE_HEADSET */: return "bt";
            default: return null;
        }
    }
    private static String nome(String t, AudioDeviceInfo d) {
        String p = d.getProductName() == null ? "" : d.getProductName().toString().trim(); boolean util = !p.isEmpty() && !p.equals(Build.MODEL);
        switch (t) { case "cel": return "Microfone do celular"; case "fio": return "Fone com fio"; case "usb": return "Fone USB" + (util ? " (" + p + ")" : ""); default: return "Fone Bluetooth" + (util ? " (" + p + ")" : ""); }
    }

    String lista() {
        JSONArray l = new JSONArray(); StringBuilder ja = new StringBuilder();
        for (String q : new String[]{"cel", "fio", "usb", "bt"}) for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) if (q.equals(tipo(d)) && ja.indexOf(q) < 0) try { ja.append(q); l.put(new JSONObject().put("id", q).put("n", nome(q, d))); } catch (Exception ignored) { }
        return l.toString();
    }
    private AudioDeviceInfo acha(String t) { for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) if (t.equals(tipo(d))) return d; return null; }

    synchronized boolean abre(String t, boolean eco) {
        fecha();
        if (n.app.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED || acha(t) == null) return false;
        Thread f = new Thread(() -> le(t, eco), "microfone"); f.setPriority(Thread.MAX_PRIORITY); fio = f; f.start(); return true;
    }

    synchronized void fecha() {
        fio = null;
        if (comBt) { comBt = false; if (Build.VERSION.SDK_INT >= 31) am.clearCommunicationDevice(); else { am.setBluetoothScoOn(false); am.stopBluetoothSco(); } }
    }

    /** O microfone do fone Bluetooth só funciona com o canal de ligação aberto, e ele demora um pouco. */
    private boolean ligaBt() throws InterruptedException {
        synchronized (this) {
            if (fio != Thread.currentThread()) return false;
            comBt = true;
            if (Build.VERSION.SDK_INT >= 31) { boolean ok = false; for (AudioDeviceInfo d : am.getAvailableCommunicationDevices()) if ("bt".equals(tipo(d))) { ok = am.setCommunicationDevice(d); break; } if (!ok) return false; }
            else { am.startBluetoothSco(); am.setBluetoothScoOn(true); }
        }
        for (int i = 0; i < 40 && fio == Thread.currentThread(); i++) { Thread.sleep(100); if (Build.VERSION.SDK_INT >= 31 ? am.getCommunicationDevice() != null && "bt".equals(tipo(am.getCommunicationDevice())) : i > 15 && am.isBluetoothScoOn()) return true; }
        return Build.VERSION.SDK_INT < 31;
    }

    @SuppressLint("MissingPermission")
    private AudioRecord grava(String t, boolean eco, int taxa) {
        try {
            int fonte = eco || t.equals("bt") ? MediaRecorder.AudioSource.VOICE_COMMUNICATION : Build.VERSION.SDK_INT >= 30 ? MediaRecorder.AudioSource.MIC : MediaRecorder.AudioSource.CAMCORDER;
            AudioRecord.Builder b = new AudioRecord.Builder().setAudioSource(fonte).setAudioFormat(new AudioFormat.Builder().setSampleRate(taxa).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()).setBufferSizeInBytes(taxa * 2 / 5);
            if (Build.VERSION.SDK_INT >= 30) b.setPrivacySensitive(true);
            AudioRecord r = b.build(); AudioDeviceInfo d = acha(t); if (d != null) r.setPreferredDevice(d);
            if (AutomaticGainControl.isAvailable()) try { AutomaticGainControl.create(r.getAudioSessionId()).setEnabled(true); } catch (Exception ignored) { }
            if (eco && AcousticEchoCanceler.isAvailable()) try { AcousticEchoCanceler.create(r.getAudioSessionId()).setEnabled(true); } catch (Exception ignored) { }
            r.startRecording(); if (r.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) return r; r.release();
        } catch (Exception e) { Log.w("MICRO", "não abriu em " + taxa, e); }
        return null;
    }

    private void le(String t, boolean eco) {
        AudioRecord r = null; int taxa = 48000, volta = 0, erros = 0; String usa = null; boolean caiu = false;
        try {
            if (t.equals("bt") && !ligaBt()) caiu = true;
            while (!caiu && fio == Thread.currentThread()) {
                if (r == null) { taxa = 48000; r = grava(t, eco, taxa); if (r == null) { taxa = 16000; r = grava(t, eco, taxa); } if (r == null) { if (++erros > 5) caiu = true; else Thread.sleep(300); continue; } }
                byte[] b = new byte[taxa / 25 * 2]; int k = 0; while (k < b.length) { int q = r.read(b, k, b.length - k); if (q <= 0) { k = -1; break; } k += q; }
                if (k < 0) { r.release(); r = null; if (++erros > 5) caiu = true; else Thread.sleep(200); continue; }
                String s = Base64.encodeToString(b, Base64.NO_WRAP); int z = taxa; Thread eu = Thread.currentThread();
                n.h.post(() -> { if (fio == eu && n.web != null) n.web.evaluateJavascript("window.__pcm&&__pcm('" + s + "'," + z + ")", null); });
                if (++volta % 25 == 10) { // confere de onde o som está vindo de verdade
                    erros = 0; AudioDeviceInfo d = r.getRoutedDevice(); String q = d == null ? null : tipo(d), nm = q == null ? "" : nome(q, d);
                    if (!nm.equals(usa)) { usa = nm; n.js("sala.micUsa(" + JSONObject.quote(nm) + ")"); }
                }
            }
        } catch (InterruptedException ignored) { }
        if (r != null) { try { r.stop(); } catch (Exception ignored) { } r.release(); }
        if (caiu && fio == Thread.currentThread()) { fecha(); n.js("sala.micCaiu()"); }
    }
}
