package com.alexizquierdo.courtbook.shared.application.port.out;

import java.time.LocalDateTime;

public interface ClockPort {

    LocalDateTime now();
}
