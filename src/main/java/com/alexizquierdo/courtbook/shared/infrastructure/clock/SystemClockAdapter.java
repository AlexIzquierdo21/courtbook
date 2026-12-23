package com.alexizquierdo.courtbook.shared.infrastructure.clock;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.shared.domain.AppZone;

import java.time.Clock;
import java.time.LocalDateTime;

// D11: wall-clock time in Europe/Madrid, whatever the JVM default zone is (UTC in Docker and CI).
public class SystemClockAdapter implements ClockPort {

    private final Clock clock;

    public SystemClockAdapter(Clock clock) {
        this.clock = clock.withZone(AppZone.ID);
    }

    @Override
    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
