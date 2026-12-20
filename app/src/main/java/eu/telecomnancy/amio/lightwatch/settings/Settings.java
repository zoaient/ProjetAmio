package eu.telecomnancy.amio.lightwatch.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.time.Duration;
import java.util.Objects;

public class Settings {
    public static final String KEY_ALERT_EMAIL = "alert_email";

    private final SharedPreferences prefs;

    public Settings(Context context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(
                Objects.requireNonNull(context, "context"));
    }

    private Settings() {
        prefs = null;
    }

    public static Settings defaults() {
        return new Settings();
    }

    public float riseThreshold() {
        return prefs == null ? 70f : prefs.getInt("rise_threshold", 70);
    }

    public Duration maxGap() {
        return Duration.ofMinutes(Long.parseLong(
                getString("max_gap_minutes", "5")));
    }

    public int pollIntervalSeconds() {
        return Integer.parseInt(getString("poll_interval_seconds", "60"));
    }

    public String alertEmail() {
        return getString(KEY_ALERT_EMAIL, "");
    }

    public int notificationStartHour() {
        return Integer.parseInt(getString("notify_start_hour", "19"));
    }

    public int notificationEndHour() {
        return Integer.parseInt(getString("notify_end_hour", "22"));
    }

    public int nightStartHour() {
        return Integer.parseInt(getString("night_start_hour", "22"));
    }

    public int nightEndHour() {
        return Integer.parseInt(getString("night_end_hour", "7"));
    }

    public boolean vibrateOnAlert() {
        return prefs == null || prefs.getBoolean("vibrate_on_alert", true);
    }

    private String getString(String key, String defaultValue) {
        return prefs == null ? defaultValue : prefs.getString(key, defaultValue);
    }
}
