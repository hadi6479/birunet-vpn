package com.glo.vpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import de.blinkt.openvpn.R;

/**
 * Feeds a fake GPS position (the VPN server's location) to Android's test location providers.
 * Works only when this app is chosen as "Mock location app" in Developer Options.
 */
public class MockLocationService extends Service {

    public static final String ACTION_START = "com.glo.vpn.MOCK_START";
    public static final String ACTION_STOP = "com.glo.vpn.MOCK_STOP";
    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LON = "lon";
    public static final String EXTRA_PLACE = "place";
    private static final String CHANNEL = "bn_mock";
    private static final int NOTIF_ID = 4711;

    private static volatile boolean running;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<String> providers = new ArrayList<>();
    private final Random rnd = new Random();
    private LocationManager lm;
    private double lat, lon;

    private final Runnable push = new Runnable() {
        @Override
        public void run() {
            for (String p : providers) {
                try {
                    lm.setTestProviderLocation(p, make(p));
                } catch (Exception ignored) {
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    public static boolean isRunning() {
        return running;
    }

    /** True if this app is selected as the mock location app. */
    @SuppressWarnings("deprecation")
    public static boolean canMock(Context c) {
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        String probe = "bn_probe";
        try {
            lm.addTestProvider(probe, false, false, false, false, true, true, true, 1, 1);
            lm.removeTestProvider(probe);
            return true;
        } catch (SecurityException e) {
            return false;
        } catch (Exception e) {
            return true;   // e.g. provider already exists -> we do have the permission
        }
    }

    public static void start(Context c, double lat, double lon, String place) {
        Intent i = new Intent(c, MockLocationService.class).setAction(ACTION_START)
                .putExtra(EXTRA_LAT, lat).putExtra(EXTRA_LON, lon).putExtra(EXTRA_PLACE, place);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    public static void stop(Context c) {
        if (!running) return;
        c.startService(new Intent(c, MockLocationService.class).setAction(ACTION_STOP));
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Ui.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        lm = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        lat = intent.getDoubleExtra(EXTRA_LAT, 0);
        lon = intent.getDoubleExtra(EXTRA_LON, 0);
        String place = intent.getStringExtra(EXTRA_PLACE);
        showNotification(place);
        setupProviders();
        running = true;
        handler.removeCallbacks(push);
        handler.post(push);
        return START_STICKY;
    }

    private void showNotification(String place) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, getString(R.string.bn_mock_channel), NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        PendingIntent stopPi = PendingIntent.getService(this, 1,
                new Intent(this, MockLocationService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName());
        PendingIntent openPi = open == null ? null : PendingIntent.getActivity(this, 2, open, PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(R.drawable.bn_ic_power)
                .setContentTitle(getString(R.string.bn_gps_title))
                .setContentText(getString(R.string.bn_gps_notif_text, place == null ? "" : place))
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, getString(R.string.bn_stop), stopPi).build());
        if (openPi != null) b.setContentIntent(openPi);
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else
            startForeground(NOTIF_ID, n);
    }

    @SuppressWarnings("deprecation")
    private void setupProviders() {
        if (!providers.isEmpty()) return;
        List<String> wanted = new ArrayList<>();
        wanted.add(LocationManager.GPS_PROVIDER);
        wanted.add(LocationManager.NETWORK_PROVIDER);
        if (Build.VERSION.SDK_INT >= 31) wanted.add(LocationManager.FUSED_PROVIDER);
        for (String p : wanted) {
            try {
                try {
                    lm.removeTestProvider(p);
                } catch (Exception ignored) {
                }
                boolean gps = LocationManager.GPS_PROVIDER.equals(p);
                lm.addTestProvider(p, !gps, gps, false, false, true, true, true, 1, 1);
                lm.setTestProviderEnabled(p, true);
                providers.add(p);
            } catch (SecurityException e) {
                stopSelf();
                return;
            } catch (Exception ignored) {
            }
        }
    }

    private Location make(String provider) {
        Location l = new Location(provider);
        // tiny drift so it looks like a real fix
        l.setLatitude(lat + (rnd.nextDouble() - 0.5) * 0.00004);
        l.setLongitude(lon + (rnd.nextDouble() - 0.5) * 0.00004);
        l.setAltitude(40);
        l.setAccuracy(5f);
        l.setSpeed(0f);
        l.setBearing(0f);
        l.setTime(System.currentTimeMillis());
        l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        if (Build.VERSION.SDK_INT >= 26) {
            l.setVerticalAccuracyMeters(3f);
            l.setSpeedAccuracyMetersPerSecond(0.1f);
            l.setBearingAccuracyDegrees(1f);
        }
        return l;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(push);
        for (String p : providers) {
            try {
                lm.setTestProviderEnabled(p, false);
                lm.removeTestProvider(p);
            } catch (Exception ignored) {
            }
        }
        providers.clear();
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
