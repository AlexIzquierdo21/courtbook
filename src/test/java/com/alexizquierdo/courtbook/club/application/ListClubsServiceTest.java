package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.usecase.ListClubsService;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ListClubsServiceTest {

    private static final OpeningHours HOURS = new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0));

    private final InMemoryClubRepository clubs = new InMemoryClubRepository();

    @Test
    void returnsEveryClub() {
        Club north = clubs.save(Club.create("Norte", "C/ Mayor 1", HOURS, List.of()));
        Club south = clubs.save(Club.create("Sur", "C/ Menor 2", HOURS, List.of()));

        assertThat(new ListClubsService(clubs).listClubs()).containsExactlyInAnyOrder(north, south);
    }
}
