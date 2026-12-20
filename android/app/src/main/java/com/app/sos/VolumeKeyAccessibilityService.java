package com.app.sos;

import android.accessibilityservice.AccessibilityService;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Vibrator;
import android.telephony.SmsManager;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class VolumeKeyAccessibilityService extends AccessibilityService {

    private static final String PREFS_NAME = "sos_prefs";
    private static final String KEY_CONTACTS = "sos_contacts";
    private static final long HOLD_MS = 6000;
    private static final long WAKE_LOCK_MAX_MS = 15000;
    private static final long MAX_CACHE_AGE_MS = 15000;
    private static final long GPS_TIMEOUT_MS = 10000;

    private PowerManager.WakeLock wakeLock;
    private Handler holdHandler;
    private Runnable holdRunnable;
    private LocationManager locationManager;
    private Vibrator vibrator;
    private boolean gpsFixReceived = false;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        holdHandler = new Handler(Looper.getMainLooper());
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false;
        }

        int action = event.getAction();
        int repeatCount = event.getRepeatCount();

        if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
            acquireWakeLock();
            startHoldTimer();
            return true;
        } else if (action == KeyEvent.ACTION_UP) {
            cancelHoldTimer();
            releaseWakeLock();
            return true;
        }

        return true;
    }

    private void acquireWakeLock() {
        releaseWakeLock();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SOSVolumeKey:WakeLock");
        wakeLock.acquire(WAKE_LOCK_MAX_MS);
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        wakeLock = null;
    }

    private void startHoldTimer() {
        cancelHoldTimer();
        holdRunnable = new Runnable() {
            @Override
            public void run() {
                triggerSOS();
            }
        };
        holdHandler.postDelayed(holdRunnable, HOLD_MS);
    }

    private void cancelHoldTimer() {
        if (holdHandler != null && holdRunnable != null) {
            holdHandler.removeCallbacks(holdRunnable);
            holdRunnable = null;
        }
    }

    private void triggerSOS() {
        if (vibrator != null) {
            vibrator.vibrate(200);
        }

        getGpsFix(new GpsCallback() {
            @Override
            public void onLocation(String locationUrl) {
                sendSmsToContacts(locationUrl);
                releaseWakeLock();
                gpsFixReceived = false;
            }

            @Override
            public void onFailure() {
                sendSmsToContacts("https://www.google.com/maps?q=26.2389,73.0243");
                releaseWakeLock();
                gpsFixReceived = false;
            }
        });
    }

    private void getGpsFix(final GpsCallback callback) {
        gpsFixReceived = false;

        if (locationManager == null) {
            callback.onFailure();
            return;
        }

        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            Location lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (lastKnown != null
                    && (System.currentTimeMillis() - lastKnown.getTime()) <= MAX_CACHE_AGE_MS) {
                callback.onLocation("https://www.google.com/maps?q="
                        + lastKnown.getLatitude() + "," + lastKnown.getLongitude());
                return;
            }

            final LocationListener gpsListener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    if (!gpsFixReceived) {
                        gpsFixReceived = true;
                        try {
                            locationManager.removeUpdates(this);
                        } catch (Exception ignored) {
                        }
                        callback.onLocation("https://www.google.com/maps?q="
                                + location.getLatitude() + "," + location.getLongitude());
                    }
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onProviderDisabled(String provider) {
                }
            };

            try {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 1000, 0, gpsListener, Looper.getMainLooper());
                holdHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!gpsFixReceived) {
                            try {
                                locationManager.removeUpdates(gpsListener);
                            } catch (Exception ignored) {
                            }
                            callback.onFailure();
                        }
                    }
                }, GPS_TIMEOUT_MS);
            } catch (SecurityException e) {
                callback.onFailure();
            }
        } else {
            callback.onFailure();
        }
    }

    private void sendSmsToContacts(String locationUrl) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String contactsJson = prefs.getString(KEY_CONTACTS, "[]");

        try {
            JSONArray contacts = new JSONArray(contactsJson);
            String smsBody = "SOS HELP ME! Loc: " + locationUrl;

            SmsManager smsManager;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                smsManager = getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }

            List<String> numbers = new ArrayList<>();
            for (int i = 0; i < contacts.length(); i++) {
                Object val = contacts.get(i);
                if (val instanceof String) {
                    String number = (String) val;
                    if (number != null && !number.trim().isEmpty()) {
                        numbers.add(number.trim());
                    }
                }
            }

            if (numbers.isEmpty()) {
                return;
            }

            String allNumbers = String.join(",", numbers);
            int flags = PendingIntent.FLAG_IMMUTABLE;
            try {
                flags = (int) PendingIntent.class.getField("FLAG_IMMUTABLE").get(null);
            } catch (Exception ignored) {
                flags = 0;
            }
            PendingIntent sentPI = PendingIntent.getBroadcast(
                    this, 0, new Intent("SOS_SENT"), flags);
            smsManager.sendTextMessage(allNumbers, null, smsBody, sentPI, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private interface GpsCallback {
        void onLocation(String locationUrl);

        void onFailure();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cancelHoldTimer();
        releaseWakeLock();
    }

    @Override
    public void onInterrupt() {
        cancelHoldTimer();
        releaseWakeLock();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used - we only care about key events
    }
}
