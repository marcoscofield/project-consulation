package com.project.consulation.untils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeUntilTest {

    private static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeZone originalTimeZone;

    @BeforeEach
    void setUp() {
        originalTimeZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @AfterEach
    void tearDown() {
        TimeZone.setDefault(originalTimeZone);
    }

    @Test
    void nowUsesBeijingTimezoneWhenJvmDefaultTimezoneIsUtc() {
        LocalDateTime expected = LocalDateTime.now(BEIJING_ZONE);

        LocalDateTime actual = LocalDateTime.parse(TimeUntil.now(), FORMATTER);

        assertWithinSeconds(actual, expected, 2);
    }

    @Test
    void nowMinusMinutesUsesBeijingTimezoneWhenJvmDefaultTimezoneIsUtc() {
        LocalDateTime expected = LocalDateTime.now(BEIJING_ZONE).minusMinutes(15);

        LocalDateTime actual = LocalDateTime.parse(TimeUntil.nowMinusMinutes(15), FORMATTER);

        assertWithinSeconds(actual, expected, 2);
    }

    private void assertWithinSeconds(LocalDateTime actual, LocalDateTime expected, long seconds) {
        long delta = Math.abs(Duration.between(actual, expected).getSeconds());
        assertTrue(delta <= seconds, "expected time within " + seconds + " seconds, but delta was " + delta);
    }
}
