package com.alexizquierdo.courtbook.reservation.domain;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CancellationPolicyTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 17, 18, 0);

    private static Money penalty(String price, Duration notice, Duration freeWindow, int percentage) {
        Reservation reservation = Reservation.create(CourtId.generate(), UserId.generate(),
                new TimeSlot(START, START.plusMinutes(90)), Money.euros(new BigDecimal(price)), START.minusDays(5));
        return new CancellationPolicy(new BookingRules(3, 14, freeWindow, percentage))
                .penaltyFor(reservation, START.minus(notice));
    }

    // R6 with the values of D6. The last case is half of 27.75, 13.875, rounded up.
    @ParameterizedTest
    @CsvSource({
            "28.00, PT48H, 0.00",
            "28.00, PT24H, 0.00",
            "28.00, PT23H59M, 14.00",
            "28.00, PT1M, 14.00",
            "27.75, PT1H, 13.88"
    })
    void chargesHalfThePriceWithLessThan24HoursNotice(String price, Duration notice, BigDecimal expected) {
        assertThat(penalty(price, notice, Duration.ofHours(24), 50)).isEqualTo(Money.euros(expected));
    }

    @ParameterizedTest
    @CsvSource({"PT48H, 0.00", "PT47H, 28.00"})
    void theWindowAndThePercentageComeFromTheRules(Duration notice, BigDecimal expected) {
        assertThat(penalty("28.00", notice, Duration.ofHours(48), 100)).isEqualTo(Money.euros(expected));
    }
}
