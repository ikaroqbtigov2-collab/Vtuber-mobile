package t.l;
import android.app.Activity; import android.media.*; import android.os.*; import android.util.Log; import android.widget.TextView;
public class A extends Activity {
 volatile boolean cal;
 void grava(String nome, int fonte, boolean reserva) { new Thread(() -> { AudioRecord r = new AudioRecord(fonte, 48000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 19200); r.startRecording(); short[] s = new short[4800]; int n = 0;
  while (true) { int k = r.read(s, 0, s.length), m = 0; for (int i = 0; i < k; i++) m = Math.max(m, Math.abs(s[i])); if (++n % 10 == 0) Log.i(nome, "pico " + m);
   if (!reserva && !cal && S.on) { AudioRecordingConfiguration c = r.getActiveRecordingConfiguration(); if (c != null && c.isClientSilenced()) { cal = true; Log.i("LADRAO", "calado, liga reserva"); grava("RESERVA", MediaRecorder.AudioSource.VOICE_RECOGNITION, true); } } } }).start(); }
 protected void onCreate(Bundle b) { super.onCreate(b); TextView t = new TextView(this); t.setText("PRISM de mentira gravando"); t.setPadding(60,300,0,0); setContentView(t); grava("LADRAO", getIntent().getIntExtra("f", MediaRecorder.AudioSource.CAMCORDER), false); } }
