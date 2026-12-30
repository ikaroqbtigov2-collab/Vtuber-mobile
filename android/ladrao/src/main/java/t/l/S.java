package t.l;
public class S extends android.accessibilityservice.AccessibilityService { static volatile boolean on; protected void onServiceConnected() { on = true; } public boolean onUnbind(android.content.Intent i) { on = false; return false; } public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent e) {} public void onInterrupt() {} }
