package com.alexizquierdo.courtbook.shared.infrastructure.config;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.shared.infrastructure.clock.SystemClockAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;

@Configuration
public class SharedConfiguration implements WebMvcConfigurer {

    @Bean
    ClockPort clockPort() {
        return new SystemClockAdapter(Clock.systemUTC());
    }

    // The API only speaks JSON. Spring reads Accept after the use case has committed, so a 406 would hide a booking
    // that is already saved.
    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer.ignoreAcceptHeader(true).defaultContentType(MediaType.APPLICATION_JSON);
    }
}
