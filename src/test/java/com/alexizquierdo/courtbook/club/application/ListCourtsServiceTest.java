package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.usecase.ListCourtsService;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class ListCourtsServiceTest {

    private static final Money PRICE = Money.euros(new BigDecimal("18.00"));

    private final InMemoryCourtRepository courts = new InMemoryCourtRepository();

    @Test
    void returnsOnlyTheCourtsOfThatClub() {
        ClubId clubId = ClubId.generate();
        Court court = courts.save(court(clubId));
        courts.save(court(ClubId.generate()));

        assertThat(new ListCourtsService(courts).listCourts(clubId)).containsExactly(court);
    }

    private static Court court(ClubId clubId) {
        return Court.create(clubId, "Pista 1", Sport.PADEL, Duration.ofMinutes(90), new CourtPricing(PRICE, PRICE));
    }
}
