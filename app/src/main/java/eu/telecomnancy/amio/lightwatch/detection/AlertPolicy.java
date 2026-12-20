package eu.telecomnancy.amio.lightwatch.detection;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

import eu.telecomnancy.amio.lightwatch.settings.Settings;

public class AlertPolicy {
    private final Settings settings;

    public AlertPolicy() {
        this(Settings.defaults());
    }

    public AlertPolicy(Settings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public AlertChannel channelFor(LocalDateTime now) {
        Objects.requireNonNull(now, "now");

        LocalTime time = now.toLocalTime();
        LocalTime nightStart = LocalTime.of(settings.nightStartHour(), 0);
        LocalTime nightEnd = LocalTime.of(settings.nightEndHour(), 0);
        LocalTime notificationStart = LocalTime.of(settings.notificationStartHour(), 0);
        LocalTime notificationEnd = LocalTime.of(settings.notificationEndHour(), 0);

        if (isWithinRange(time, nightStart, nightEnd)) {
            return AlertChannel.EMAIL;
        }

        boolean weekend = now.getDayOfWeek() == DayOfWeek.SATURDAY
                || now.getDayOfWeek() == DayOfWeek.SUNDAY;
        if (weekend && isWithinRange(time, notificationStart, notificationEnd)) {
            return AlertChannel.EMAIL;
        }
        if (!weekend && isWithinRange(time, notificationStart, notificationEnd)) {
            return AlertChannel.NOTIFICATION;
        }
        return AlertChannel.NONE;
    }

    private boolean isWithinRange(LocalTime time, LocalTime start, LocalTime end) {
        boolean atOrAfterStart = time.isAfter(start) || time.equals(start);
        if (start.isBefore(end)) {
            return atOrAfterStart && time.isBefore(end);
        }
        return atOrAfterStart || time.isBefore(end);
    }
}
