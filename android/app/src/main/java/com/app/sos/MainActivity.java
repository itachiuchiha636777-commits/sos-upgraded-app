package com.app.sos;

import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.WebView;
import com.getcapacitor.BridgeActivity;

/**
 * MainActivity for the Smart Offline SOS APK (Capacitor).
 *
 * Hardware Volume Down key forwarding:
 *   Android normally intercepts VOLUME_DOWN to change media volume.
 *   We override onKeyDown/onKeyUp so that holding the hardware Volume Down
 *   button is forwarded into the WebView as a KeyboardEvent with
 *   key === "VolumeDown" / code === "VolumeDown".
 *
 * The web JS (index.html) already listens for:
 *   window.addEventListener("keydown", ...)  -> starts the 6s hold timer
 *   window.addEventListener("keyup", ...)    -> cancels the hold timer
 * So the same 6-second Volume Down SOS trigger works inside the APK.
 */
public class MainActivity extends BridgeActivity {

  @Override
  public void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    // Optional: keep screen on during an emergency hold
    // getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  }

  /* ----------------------------------------------------------------
   *  KEYCODE_VOLUME_DOWN -> WebView "VolumeDown" KeyboardEvent
   * ---------------------------------------------------------------- */

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
      dispatchVolumeKeyToWebView("keydown");
      return true; // consumed: do not change system volume
    }
    return super.onKeyDown(keyCode, event);
  }

  @Override
  public boolean onKeyUp(int keyCode, KeyEvent event) {
    if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
      dispatchVolumeKeyToWebView("keyup");
      return true; // consumed
    }
    return super.onKeyUp(keyCode, event);
  }

  /**
   * Inject a synthetic KeyboardEvent into the WebView so the web JS sees
   * key === "VolumeDown" (matching isVolumeDownKey() in index.html).
   */
  private void dispatchVolumeKeyToWebView(String type) {
    final WebView webView = getBridge().getWebView();
    if (webView == null) {
      return;
    }
    // Run on the WebView thread so evaluateJavascript is safe.
    webView.post(new Runnable() {
      @Override
      public void run() {
        String js =
            "(function() {\n" +
            "  try {\n" +
            "    var e = new KeyboardEvent('" + type + "', {\n" +
            "      key: 'VolumeDown',\n" +
            "      code: 'VolumeDown',\n" +
            "      keyCode: 25,\n" +
            "      which: 25,\n" +
            "      bubbles: true,\n" +
            "      cancelable: true\n" +
            "    });\n" +
            "    document.dispatchEvent(e);\n" +
            "    window.dispatchEvent(e);\n" +
            "  } catch (err) { console.log('Volume key forward error: ' + err); }\n" +
            "})();";
        webView.evaluateJavascript(js, null);
      }
    });
  }
}
