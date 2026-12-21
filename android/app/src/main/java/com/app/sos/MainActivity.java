package com.app.sos;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.getcapacitor.BridgeActivity;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BridgeActivity {

    private static final String PREFS_NAME = "sos_prefs";
    private static final String KEY_CONTACTS = "sos_contacts";
    private static final int REQUEST_CODE_PERMISSIONS_STEP1 = 1001;
    private static final int REQUEST_CODE_PERMISSIONS_STEP2 = 1002;

    private AndroidSOS androidSOS;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        // super.onCreate() MUST be called first before accessing this.bridge or getWebView()
        super.onCreate(savedInstanceState);
        androidSOS = new AndroidSOS(this);
        registerJavaScriptInterface();
        requestPermissionsStep1();
    }

    private void registerJavaScriptInterface() {
        try {
            // Capacitor 6 returns android.webkit.WebView directly from getBridge().getWebView()
            WebView webView = getBridge().getWebView();
            if (webView != null) {
                webView.addJavascriptInterface(androidSOS, "AndroidSOS");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void requestPermissionsStep1() {
        try {
            List<String> missing = new ArrayList<>();
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                missing.add(android.Manifest.permission.SEND_SMS);
            }
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                missing.add(android.Manifest.permission.ACCESS_FINE_LOCATION);
            }
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                missing.add(android.Manifest.permission.ACCESS_COARSE_LOCATION);
            }
            if (!missing.isEmpty()) {
                ActivityCompat.requestPermissions(
                        this,
                        missing.toArray(new String[0]),
                        REQUEST_CODE_PERMISSIONS_STEP1);
            } else {
                requestPermissionsStep2();
            }
        } catch (Exception e) {
            e.printStackTrace();
            requestPermissionsStep2();
        }
    }

    private void requestPermissionsStep2() {
        try {
            // Only request ACCESS_BACKGROUND_LOCATION if ACCESS_FINE_LOCATION is already granted
            // (required on Android 11+)
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(
                            this,
                            new String[]{android.Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                            REQUEST_CODE_PERMISSIONS_STEP2);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS_STEP1) {
            requestPermissionsStep2();
        }
    }

    /**
     * JavaScriptInterface exposed to the WebView as window.AndroidSOS.
     * Allows saving emergency contacts to SharedPreferences and opening
     * Android Accessibility Settings so the user can enable
     * VolumeKeyAccessibilityService.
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
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @JavascriptInterface
        public void openAccessibilitySettings() {
            try {
                Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @JavascriptInterface
        public String getSavedContacts() {
            try {
                SharedPreferences prefs =
                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                return prefs.getString(KEY_CONTACTS, "[]");
            } catch (Exception e) {
                e.printStackTrace();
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
            } catch (Exception e) {
                e.printStackTrace();
            }
            return false;
        }
    }
}
