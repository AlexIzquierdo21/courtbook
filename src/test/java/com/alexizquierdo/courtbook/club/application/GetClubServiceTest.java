package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.usecase.GetClubService;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetClubServiceTest {

    private final InMemoryClubRepository clubs = new InMemoryClubRepository();
    private final GetClubService service = new GetClubService(clubs);

    @Test
    void returnsTheStoredClub() {
        Club club = clubs.save(Club.create("Norte", "C/ Mayor 1",
                new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0)), List.of()));

        assertThat(service.getClubById(club.getId())).isEqualTo(club);
    }

    @Test
    void throwsClubNotFoundForAnUnknownId() {
        assertThatThrownBy(() -> service.getClubById(ClubId.generate()))
                .isInstanceOf(ClubNotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "CLUB_NOT_FOUND");
    }
}
