package com.alexizquierdo.courtbook.shared.domain;

import java.time.ZoneId;

// D11: every LocalDateTime in the application is local time in this zone.
public class AppZone {

    public static final ZoneId ID = ZoneId.of("Europe/Madrid");

    private AppZone() {
    }
}
