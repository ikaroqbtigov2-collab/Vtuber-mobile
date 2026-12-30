package com.ikaro.vtubermobile;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * Só existe pra o Android deixar o app ouvir o microfone junto com o app da live.
 * Não recebe eventos, não lê a tela e não toca em nada.
 */
public class EscutaService extends AccessibilityService {
    static volatile boolean ligado;
    @Override protected void onServiceConnected() { ligado = true; Nucleo.de(this).js("sala.divisao()"); }
    @Override public boolean onUnbind(android.content.Intent i) { ligado = false; Nucleo.de(this).js("sala.divisao()"); return super.onUnbind(i); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
