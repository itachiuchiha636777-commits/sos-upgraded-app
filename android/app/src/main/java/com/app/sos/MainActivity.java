package com.app.sos;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.BridgeActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Crash-proof MainActivity for Android 14 / 15.
 *
 * Rules enforced here:
 *  1. super.onCreate(savedInstanceState) is ALWAYS the very first call.
 *  2. ALL custom WebView bridge registration happens inside
 *     try-catch (Throwable) and is posted via
 *     getWindow().getDecorView().post(...) so this.bridge and the WebView
 *     are guaranteed to be fully initialized before addJavascriptInterface().
 *  3. We NEVER auto-launch Accessibility Settings during onCreate() and we
 *     NEVER request ACCESS_BACKGROUND_LOCATION. Only SEND_SMS and
 *     ACCESS_FINE_LOCATION are requested, safely inside try-catch.
 *     The user opens Accessibility Settings from the UI via
 *     AndroidSOS.openAccessibilitySettings().
 *  4. No Throwable may ever escape this class and kill the process.
 */
public class MainActivity extends BridgeActivity {

    private static final String PREFS_NAME = "sos_prefs";
    private static final String KEY_CONTACTS = "sos_contacts";
    private static final int REQUEST_CODE_PERMISSIONS = 1001;

    private AndroidSOS androidSOS;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        // super.onCreate() MUST be called first: it initializes this.bridge,
        // the WebView and all Capacitor plugins. Touching them before this
        // point is the #1 cause of instant startup crashes on Android 14/15.
        super.onCreate(savedInstanceState);

        try {
            androidSOS = new AndroidSOS(this);
        } catch (Throwable t) {
            t.printStackTrace();
        }

        // Register the JS bridge only after the window/decor view exists.
        registerJavaScriptInterfaceSafely();

        // Request ONLY SEND_SMS + ACCESS_FINE_LOCATION, safely.
        // (No ACCESS_BACKGROUND_LOCATION, no Accessibility Settings launch.)
        requestRuntimePermissionsSafely();
    }

    /**
     * Posts bridge registration onto the decor view so this.bridge and the
     * WebView are guaranteed initialized, then wraps the whole thing in
     * try-catch (Throwable) so a failure can never crash the activity.
     */
    private void registerJavaScriptInterfaceSafely() {
        try {
            if (getWindow() == null) {
                return;
            }
            final View decorView = getWindow().getDecorView();
            if (decorView == null) {
                return;
            }
            decorView.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (getBridge() == null || androidSOS == null) {
                            return;
                        }
                        WebView webView = getBridge().getWebView();
                        if (webView != null) {
                            webView.addJavascriptInterface(androidSOS, "AndroidSOS");
                        }
                    } catch (Throwable t) {
                        // Never let a bridge failure take the app down.
                        t.printStackTrace();
                    }
                }
            });
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    /**
     * Requests only SEND_SMS and ACCESS_FINE_LOCATION, inside try-catch
     * (Throwable). ACCESS_BACKGROUND_LOCATION is deliberately NEVER requested
     * here: chained/simultaneous background-location requests are a known
     * startup-killer flow on Android 14/15.
     */
    private void requestRuntimePermissionsSafely() {
        try {
            List<String> missing = new ArrayList<>();
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.SEND_SMS)
                    != PackageManager.PERMISSION_GRANTED) {
                missing.add(android.Manifest.permission.SEND_SMS);
            }
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                missing.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
            }
            if (!missing.isEmpty()) {
                ActivityCompat.requestPermissions(
                        this,
                        missing.toArray(new String[0]),
                        REQUEST_CODE_PERMISSIONS);
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        try {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    /**
     * JavaScriptInterface exposed to the WebView as window.AndroidSOS.
     * Allows saving emergency contacts to SharedPreferences and opening
     * Android Accessibility Settings so the user can manually enable
     * VolumeKeyAccessibilityService (never auto-launched by the app).
     */
    public class AndroidSOS {
        private final Context context;

        public AndroidSOS(Context context) {
            this.context = context;
        }

        @JavascriptInterface
        public void saveContacts(String jsonArray) {
            try {
                SharedPreferences prefs =
                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();
                editor.putString(KEY_CONTACTS, jsonArray);
                editor.apply();
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }

        @JavascriptInterface
        public void openAccessibilitySettings() {
            try {
                Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }

        @JavascriptInterface
        public String getSavedContacts() {
            try {
                SharedPreferences prefs =
                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                String saved = prefs.getString(KEY_CONTACTS, "[]");
                return saved != null ? saved : "[]";
            } catch (Throwable t) {
                t.printStackTrace();
                return "[]";
            }
        }

        @JavascriptInterface
        public boolean isAccessibilityServiceEnabled() {
            try {
                int enabled =
                        android.provider.Settings.Secure.getInt(
                                context.getContentResolver(),
                                android.provider.Settings.Secure.ACCESSIBILITY_ENABLED,
                                0);
                if (enabled == 1) {
                    String services =
                            android.provider.Settings.Secure.getString(
                                    context.getContentResolver(),
                                    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
                    if (services != null
                            && services.contains(
                                    "com.app.sos/.VolumeKeyAccessibilityService")) {
                        return true;
                    }
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }
            return false;
        }
    }
}
