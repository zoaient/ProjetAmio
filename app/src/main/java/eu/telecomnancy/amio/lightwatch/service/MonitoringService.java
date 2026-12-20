package eu.telecomnancy.amio.lightwatch.service;


import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import eu.telecomnancy.amio.lightwatch.R;
import eu.telecomnancy.amio.lightwatch.detection.AlertChannel;
import eu.telecomnancy.amio.lightwatch.detection.AlertPolicy;
import eu.telecomnancy.amio.lightwatch.detection.MoteStateStore;
import eu.telecomnancy.amio.lightwatch.model.MoteReading;
import eu.telecomnancy.amio.lightwatch.notification.Notifications;
import eu.telecomnancy.amio.lightwatch.settings.Settings;
import eu.telecomnancy.amio.lightwatch.ui.MainActivity;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class MonitoringService extends Service {
    private static final String TAG = "MonitoringService";
    private static final int NOTIF_ID_ONGOING = 1;
    private static final int NOTIF_ID_ALERTS = 2;
    private static final int REQ_MAIL = 3;
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM);

    public static final String ACTION_READINGS = "eu.telecomnancy.amio.lightwatch.ACTION_READINGS";
    public static final String EXTRA_SUCCESS = "success";
    public static final String EXTRA_TURNED_ON = "turned_on";
    public static final String EXTRA_TIMESTAMP = "timestamp";
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> pollingTask;
    private MonitoringEngine monitoringEngine;
    private Settings settings;
    private AlertPolicy alertPolicy;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate");
        settings = new Settings(getApplicationContext());
        alertPolicy = new AlertPolicy(settings);
        monitoringEngine = MonitoringEngine.getInstance(getApplicationContext());
        scheduler = Executors.newSingleThreadScheduledExecutor();
        Notifications.createNotificationChannels(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand");
        startForeground(NOTIF_ID_ONGOING, buildOngoingNotification());
        if (pollingTask == null) {
            pollingTask = scheduler.scheduleWithFixedDelay(
                    this::poll, 0, settings.pollIntervalSeconds(), TimeUnit.SECONDS);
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
            AlertChannel channel = alertPolicy.channelFor(LocalDateTime.now());
            if (channel == AlertChannel.NOTIFICATION) {
                notifyTurnedOn(result);
            } else if (channel == AlertChannel.EMAIL) {
                Set<String> lightsOn = transitions.getTurnedOn();
                if (!lightsOn.isEmpty()) {
                    if (settings.alertEmail().isEmpty()) {
                        Log.i(TAG, "Envoi d’e-mail différé au T.P. 4 : aucune adresse configurée");
                    } else {
                        Intent email = new Intent(Intent.ACTION_SENDTO);
                        email.setData(Uri.parse("mailto:"));
                        email.putExtra(Intent.EXTRA_EMAIL, new String[]{settings.alertEmail()});
                        email.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject));
                        email.putExtra(
                                Intent.EXTRA_TEXT, buildEmailBody(lightsOn, result.getReadings()));
                        notifyEmailAlert(email);
                    }
                }
            }

            Intent readingsIntent = new Intent(ACTION_READINGS);
            readingsIntent.setPackage(getPackageName());
            readingsIntent.putExtra(EXTRA_SUCCESS, true);
            readingsIntent.putExtra(EXTRA_TURNED_ON,
                    transitions.getTurnedOn().toArray(new String[0]));
            readingsIntent.putExtra(EXTRA_TIMESTAMP, System.currentTimeMillis());
            sendBroadcast(readingsIntent);
        } catch (Throwable failure) {
            Log.e(TAG, "Échec du relevé périodique", failure);
        }
    }

    private void notifyTurnedOn(MonitoringEngine.MonitoringResult result) {
        Set<String> turnedOn = result.getTransitions().getTurnedOn();
        if (turnedOn.isEmpty()) {
            return;
        }

        Map<String, String> timesByMote = new HashMap<>();
        for (MoteReading reading : result.getReadings()) {
            if (turnedOn.contains(reading.getMoteId())) {
                timesByMote.put(reading.getMoteId(), TIME_FORMATTER.format(
                        reading.getTimestamp().atZone(ZoneId.systemDefault())));
            }
        }

        List<String> sensorSummaries = new ArrayList<>();
        for (String moteId : turnedOn) {
            String time = timesByMote.get(moteId);
            if (time == null) {
                throw new IllegalStateException("Aucun relevé trouvé pour le capteur " + moteId);
            }
            sensorSummaries.add(getString(R.string.notification_alert_sensor_time, moteId, time));
        }

        PendingIntent openApp = PendingIntent.getActivity(
                this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(this, Notifications.CHANNEL_ALERTS)
                .setContentTitle(getString(R.string.notification_alert_title))
                .setContentText(getString(
                        R.string.notification_alert_text, String.join(", ", sensorSummaries)))
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build();
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.notify(NOTIF_ID_ALERTS, notification);
    }

    private void notifyEmailAlert(Intent email) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, Notifications.CHANNEL_ALERTS)
                        .setContentTitle(getString(R.string.notification_alert_title))
                        .setContentText(getString(R.string.email_body_intro))
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setAutoCancel(true);

        if (email.resolveActivity(getPackageManager()) == null) {
            Log.w(TAG, "Aucune application ne peut traiter l’Intent mailto");
            builder.setContentText(getString(R.string.email_no_handler));
        } else {
            Intent chooser = Intent.createChooser(
                    email, getString(R.string.email_chooser));
            PendingIntent sendMail = PendingIntent.getActivity(
                    this, REQ_MAIL, chooser,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            builder.addAction(
                    R.drawable.ic_mail, getString(R.string.action_send_mail), sendMail);
        }

        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.notify(NOTIF_ID_ALERTS, builder.build());
    }

    private String buildEmailBody(Set<String> lightsOn, List<MoteReading> readings) {
        Map<String, MoteReading> readingsByMote = new HashMap<>();
        for (MoteReading reading : readings) {
            readingsByMote.put(reading.getMoteId(), reading);
        }

        List<String> sensorSummaries = new ArrayList<>();
        for (String moteId : lightsOn) {
            MoteReading reading = readingsByMote.get(moteId);
            if (reading == null) {
                throw new IllegalStateException("Aucun relevé trouvé pour le capteur " + moteId);
            }
            String timestamp = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                    .format(reading.getTimestamp().atZone(ZoneId.systemDefault()));
            sensorSummaries.add(getString(
                    R.string.email_sensor_reading, moteId, reading.getLuminosity(), timestamp));
        }
        return getString(R.string.email_body_intro) + "\n\n"
                + String.join("\n", sensorSummaries);
    }

    private Notification buildOngoingNotification() {
        PendingIntent openApp = PendingIntent.getActivity(
                this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, Notifications.CHANNEL_MONITORING)
                .setContentTitle(getString(R.string.notification_monitoring_title))
                .setContentText(getString(R.string.notification_monitoring_text))
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .setContentIntent(openApp)
                .build();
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