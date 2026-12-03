package com.alexizquierdo.courtbook.shared.infrastructure.config;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.shared.infrastructure.clock.SystemClockAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class SharedConfiguration {

    @Bean
    ClockPort clockPort() {
        return new SystemClockAdapter(Clock.systemUTC());
    }
}
