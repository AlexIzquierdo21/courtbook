package com.alexizquierdo.courtbook.shared.infrastructure.clock;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class SystemClockAdapterTest {

    // The base clock is UTC, like the JVM in Docker and CI; the adapter must still answer in Madrid time.
    @ParameterizedTest
    @CsvSource({
            "2026-01-15T10:00:00Z, 2026-01-15T11:00:00", // CET, UTC+1
            "2026-07-01T10:00:00Z, 2026-07-01T12:00:00", // CEST, UTC+2
            "2026-12-31T23:30:00Z, 2027-01-01T00:30:00", // the local date can differ from the UTC one
            "2026-01-15T10:00:00.123456789Z, 2026-01-15T11:00:00.123456" // the columns keep microseconds
    })
    void nowIsMadridWallClockTime(Instant instant, LocalDateTime expected) {
        SystemClockAdapter adapter = new SystemClockAdapter(Clock.fixed(instant, ZoneOffset.UTC));

        assertThat(adapter.now()).isEqualTo(expected);
    }
}
