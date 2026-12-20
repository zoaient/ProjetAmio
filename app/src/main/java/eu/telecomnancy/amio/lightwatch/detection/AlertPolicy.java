package eu.telecomnancy.amio.lightwatch.detection;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

public class AlertPolicy {
    private static final LocalTime EVENING_START = LocalTime.of(19, 0);
    private static final LocalTime QUIET_START = LocalTime.of(23, 0);
    private static final LocalTime QUIET_END = LocalTime.of(6, 0);

    public AlertChannel channelFor(LocalDateTime now) {
        Objects.requireNonNull(now, "now");

        LocalTime time = now.toLocalTime();
        if (isWithinRange(time, QUIET_START, QUIET_END)) {
            return AlertChannel.EMAIL;
        }

        boolean weekend = now.getDayOfWeek() == DayOfWeek.SATURDAY
                || now.getDayOfWeek() == DayOfWeek.SUNDAY;
        if (weekend && isWithinRange(time, EVENING_START, QUIET_START)) {
            return AlertChannel.EMAIL;
        }
        if (!weekend && isWithinRange(time, EVENING_START, QUIET_START)) {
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
