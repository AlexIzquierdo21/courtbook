package com.alexizquierdo.courtbook.shared.infrastructure.clock;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

// D11: wall-clock time in Europe/Madrid, whatever the JVM default zone is (UTC in Docker and CI).
public class SystemClockAdapter implements ClockPort {

    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");

    private final Clock clock;

    public SystemClockAdapter(Clock clock) {
        this.clock = clock.withZone(ZONE);
    }

    @Override
    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
