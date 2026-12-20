package eu.telecomnancy.amio.lightwatch.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import eu.telecomnancy.amio.lightwatch.R;

public final class Notifications {
    public static final String CHANNEL_MONITORING = "channel_monitoring";
    public static final String CHANNEL_ALERTS = "channel_alerts";

    private Notifications() {
    }

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel monitoring = new NotificationChannel(
                    CHANNEL_MONITORING,
                    context.getString(R.string.channel_monitoring_name),
                    NotificationManager.IMPORTANCE_LOW);
            monitoring.setDescription(context.getString(R.string.channel_monitoring_desc));

            NotificationChannel alerts = new NotificationChannel(
                    CHANNEL_ALERTS,
                    context.getString(R.string.channel_alerts_name),
                    NotificationManager.IMPORTANCE_HIGH);
            alerts.setDescription(context.getString(R.string.channel_alerts_desc));

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(monitoring);
            manager.createNotificationChannel(alerts);
        }
    }
}
