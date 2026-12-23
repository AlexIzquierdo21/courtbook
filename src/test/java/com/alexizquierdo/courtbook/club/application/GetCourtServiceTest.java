package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.usecase.GetCourtService;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetCourtServiceTest {

    private final InMemoryCourtRepository courts = new InMemoryCourtRepository();
    private final GetCourtService service = new GetCourtService(courts);

    @Test
    void returnsTheStoredCourt() {
        Money price = Money.euros(new BigDecimal("18.00"));
        Court court = courts.save(Court.create(ClubId.generate(), "Pista 1", Sport.PADEL, Duration.ofMinutes(90),
                new CourtPricing(price, price)));

        assertThat(service.getCourtById(court.getId())).isEqualTo(court);
    }

    @Test
    void throwsCourtNotFoundForAnUnknownId() {
        assertThatThrownBy(() -> service.getCourtById(CourtId.generate()))
                .isInstanceOf(CourtNotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "COURT_NOT_FOUND");
    }
}
