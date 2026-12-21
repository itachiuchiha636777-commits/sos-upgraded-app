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

/**
 * Crash-proof Volume Key Accessibility Service.
 *
 * Every single system call (onServiceConnected, onKeyEvent, LocationManager,
 * Vibrator, SmsManager, WakeLock, ...) is wrapped in try-catch (Throwable) so
 * no exception can ever crash the process or force Android to disable the
 * service.
 */
public class VolumeKeyAccessibilityService extends AccessibilityService {

    private static final String PREFS_NAME = "sos_prefs";
    private static final String KEY_CONTACTS = "sos_contacts";
    private static final long HOLD_MS = 6000;
    private static final long WAKE_LOCK_MAX_MS = 15000;
    private static final long MAX_CACHE_AGE_MS = 15000;
    private static final long GPS_TIMEOUT_MS = 10000;
    private static final String FALLBACK_LOCATION_URL =
            "https://www.google.com/maps?q=26.2389,73.0243";

    private PowerManager.WakeLock wakeLock;
    private Handler holdHandler;
    private Runnable holdRunnable;
    private LocationManager locationManager;
    private Vibrator vibrator;
    private volatile boolean gpsFixReceived = false;

    @Override
    protected void onServiceConnected() {
        try {
            super.onServiceConnected();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            holdHandler = new Handler(Looper.getMainLooper());
        } catch (Throwable t) {
            t.printStackTrace();
        }
        try {
            locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        } catch (Throwable t) {
            t.printStackTrace();
            locationManager = null;
        }
        try {
            vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        } catch (Throwable t) {
            t.printStackTrace();
            vibrator = null;
        }
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        try {
            if (event == null || event.getKeyCode() != KeyEvent.KEYCODE_VOLUME_DOWN) {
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
        } catch (Throwable t) {
            // Never let a key-event failure crash the service; let the
            // system handle the key normally instead.
            t.printStackTrace();
            return false;
        }
    }

    private void acquireWakeLock() {
        try {
            releaseWakeLock();
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm == null) {
                return;
            }
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SOSVolumeKey:WakeLock");
            if (wakeLock != null && !wakeLock.isHeld()) {
                wakeLock.acquire(WAKE_LOCK_MAX_MS);
            }
        } catch (Throwable t) {
            t.printStackTrace();
            wakeLock = null;
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        } catch (Throwable t) {
            t.printStackTrace();
        } finally {
            wakeLock = null;
        }
    }

    private void startHoldTimer() {
        try {
            cancelHoldTimer();
            if (holdHandler == null) {
                holdHandler = new Handler(Looper.getMainLooper());
            }
            holdRunnable = new Runnable() {
                @Override
                public void run() {
                    try {
                        triggerSOS();
                    } catch (Throwable t) {
                        t.printStackTrace();
                    }
                }
            };
            holdHandler.postDelayed(holdRunnable, HOLD_MS);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void cancelHoldTimer() {
        try {
            if (holdHandler != null && holdRunnable != null) {
                holdHandler.removeCallbacks(holdRunnable);
            }
        } catch (Throwable t) {
            t.printStackTrace();
        } finally {
            holdRunnable = null;
        }
    }

    private void triggerSOS() {
        try {
            safeVibrate(200);
        } catch (Throwable t) {
            t.printStackTrace();
        }

        try {
            getGpsFix(new GpsCallback() {
                @Override
                public void onLocation(String locationUrl) {
                    try {
                        sendSmsToContacts(locationUrl);
                    } catch (Throwable t) {
                        t.printStackTrace();
                    } finally {
                        releaseWakeLock();
                        gpsFixReceived = false;
                    }
                }

                @Override
                public void onFailure() {
                    try {
                        sendSmsToContacts(FALLBACK_LOCATION_URL);
                    } catch (Throwable t) {
                        t.printStackTrace();
                    } finally {
                        releaseWakeLock();
                        gpsFixReceived = false;
                    }
                }
            });
        } catch (Throwable t) {
            t.printStackTrace();
            // Absolute fallback: still try to send an SMS with the default
            // location so the SOS never silently fails.
            try {
                sendSmsToContacts(FALLBACK_LOCATION_URL);
            } catch (Throwable ignored) {
            }
            releaseWakeLock();
        }
    }

    private void safeVibrate(long millis) {
        try {
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(millis);
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void getGpsFix(final GpsCallback callback) {
        try {
            gpsFixReceived = false;

            if (locationManager == null) {
                callback.onFailure();
                return;
            }

            if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                callback.onFailure();
                return;
            }

            Location lastKnown =
                    locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (lastKnown != null
                    && (System.currentTimeMillis() - lastKnown.getTime()) <= MAX_CACHE_AGE_MS) {
                callback.onLocation("https://www.google.com/maps?q="
                        + lastKnown.getLatitude() + "," + lastKnown.getLongitude());
                return;
            }

            final LocationListener gpsListener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    try {
                        if (!gpsFixReceived && location != null) {
                            gpsFixReceived = true;
                            try {
                                locationManager.removeUpdates(this);
                            } catch (Throwable ignored) {
                            }
                            callback.onLocation("https://www.google.com/maps?q="
                                    + location.getLatitude() + "," + location.getLongitude());
                        }
                    } catch (Throwable t) {
                        t.printStackTrace();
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
            } catch (Throwable t) {
                t.printStackTrace();
                callback.onFailure();
                return;
            }

            if (holdHandler != null) {
                holdHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (!gpsFixReceived) {
                                try {
                                    locationManager.removeUpdates(gpsListener);
                                } catch (Throwable ignored) {
                                }
                                callback.onFailure();
                            }
                        } catch (Throwable t) {
                            t.printStackTrace();
                        }
                    }
                }, GPS_TIMEOUT_MS);
            } else {
                // No handler available: fall back after a plain delayed check.
                callback.onFailure();
            }
        } catch (Throwable t) {
            t.printStackTrace();
            try {
                callback.onFailure();
            } catch (Throwable ignored) {
            }
        }
    }

    private void sendSmsToContacts(String locationUrl) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String contactsJson = prefs.getString(KEY_CONTACTS, "[]");
            if (contactsJson == null) {
                contactsJson = "[]";
            }

            JSONArray contacts = new JSONArray(contactsJson);
            String smsBody = "SOS HELP ME! Loc: " + locationUrl;

            SmsManager smsManager;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                smsManager = getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }
            if (smsManager == null) {
                return;
            }

            List<String> numbers = new ArrayList<>();
            for (int i = 0; i < contacts.length(); i++) {
                Object val = contacts.get(i);
                if (val instanceof String) {
                    String number = ((String) val).trim();
                    if (!number.isEmpty()) {
                        numbers.add(number);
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
            } catch (Throwable ignored) {
                flags = 0;
            }
            PendingIntent sentPI = PendingIntent.getBroadcast(
                    this, 0, new Intent("SOS_SENT"), flags);
            smsManager.sendTextMessage(allNumbers, null, smsBody, sentPI, null);
        } catch (Throwable t) {
            // SMS failure must never crash the accessibility service.
            t.printStackTrace();
        }
    }

    private interface GpsCallback {
        void onLocation(String locationUrl);

        void onFailure();
    }

    @Override
    public void onDestroy() {
        try {
            cancelHoldTimer();
            releaseWakeLock();
        } catch (Throwable t) {
            t.printStackTrace();
        } finally {
            try {
                super.onDestroy();
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
    }

    @Override
    public void onInterrupt() {
        try {
            cancelHoldTimer();
            releaseWakeLock();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used - we only care about key events
    }
}
