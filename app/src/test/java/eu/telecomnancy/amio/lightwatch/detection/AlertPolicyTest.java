package eu.telecomnancy.amio.lightwatch.detection;

import org.junit.Test;

import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class AlertPolicyTest {
    private final AlertPolicy policy = new AlertPolicy();

    @Test
    public void weekdayEveningUsesNotificationsUntilEleven() {
        assertChannel("2026-12-21T19:00", AlertChannel.NOTIFICATION);
        assertChannel("2026-12-25T22:59", AlertChannel.NOTIFICATION);
        assertChannel("2026-12-25T23:00", AlertChannel.EMAIL);
    }

    @Test
    public void weekendEveningUsesEmail() {
        assertChannel("2026-12-26T19:00", AlertChannel.EMAIL);
        assertChannel("2026-12-27T22:59", AlertChannel.EMAIL);
    }

    @Test
    public void overnightRangeCrossesMidnightAndEndsExclusivelyAtSix() {
        assertChannel("2026-12-21T23:00", AlertChannel.EMAIL);
        assertChannel("2026-12-22T00:00", AlertChannel.EMAIL);
        assertChannel("2026-12-22T05:59", AlertChannel.EMAIL);
        assertChannel("2026-12-22T06:00", AlertChannel.NONE);
    }

    @Test
    public void daytimeUsesNoChannel() {
        assertChannel("2026-12-21T18:59", AlertChannel.NONE);
        assertChannel("2026-12-26T12:00", AlertChannel.NONE);
    }

    private void assertChannel(String dateTime, AlertChannel expected) {
        assertEquals(expected, policy.channelFor(LocalDateTime.parse(dateTime)));
    }
}
