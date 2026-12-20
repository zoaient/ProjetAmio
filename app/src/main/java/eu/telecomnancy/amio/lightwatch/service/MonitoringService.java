package eu.telecomnancy.amio.lightwatch.service;


import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import eu.telecomnancy.amio.lightwatch.R;
import eu.telecomnancy.amio.lightwatch.detection.MoteStateStore;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class MonitoringService extends Service {
    private static final String TAG = "MonitoringService";
    private static final String CHANNEL_ID = "lightwatch_monitoring";
    private static final int NOTIF_ID_ONGOING = 1;
    private static final long INTERVAL_SECONDS = 30;

    public static final String ACTION_READINGS = "eu.telecomnancy.amio.lightwatch.ACTION_READINGS";
    public static final String EXTRA_LIGHTS_ON = "lights_on";
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> pollingTask;
    private MonitoringEngine monitoringEngine;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate");
        monitoringEngine = MonitoringEngine.getInstance(getApplicationContext());
        scheduler = Executors.newSingleThreadScheduledExecutor();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand");
        startForeground(NOTIF_ID_ONGOING, buildOngoingNotification());
        if (pollingTask == null) {
            pollingTask = scheduler.scheduleWithFixedDelay(
                    this::poll, 0, INTERVAL_SECONDS, TimeUnit.SECONDS);
        }
        return START_STICKY;
    }

    private void poll() {
        try {
            MonitoringEngine.MonitoringResult result = monitoringEngine.monitor();
            MoteStateStore.Transitions transitions = result.getTransitions();
            Log.i(TAG, "Relevé : " + result.getReadings().size()
                    + " capteurs, allumages=" + transitions.getTurnedOn()
                    + ", extinctions=" + transitions.getTurnedOff());
        } catch (Throwable failure) {
            Log.e(TAG, "Échec du relevé périodique", failure);
        }
    }

    private Notification buildOngoingNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.status_running))
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "onDestroy");
        scheduler.shutdownNow();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}