package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

// The ranges are tested in BookingRulesTest, and the values of application.yaml in ReservationIntegrationTest.
class BookingRulesPropertiesTest {

    @EnableConfigurationProperties(BookingRulesProperties.class)
    static class Properties {
    }

    @ParameterizedTest
    @CsvSource({
            "max-active-reservations, maxActiveReservations",
            "max-advance-days, maxAdvanceDays",
            "free-cancellation-window, freeCancellationWindow",
            "penalty-percentage, penaltyPercentage"
    })
    void aMissingKeyStopsTheStartup(String missing, String field) {
        String[] others = Stream.of("max-active-reservations=3", "max-advance-days=14",
                        "free-cancellation-window=24h", "penalty-percentage=50")
                .filter(property -> !property.startsWith(missing))
                .map("courtbook.booking-rules."::concat)
                .toArray(String[]::new);

        new ApplicationContextRunner().withUserConfiguration(Properties.class).withPropertyValues(others)
                .run(context -> assertThat(context).getFailure().rootCause()
                        .hasMessageContaining("on field '" + field + "': rejected value [null]"));
    }
}
