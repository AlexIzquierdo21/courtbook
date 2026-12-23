package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNameAlreadyExistsException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Same @Import as ClubPersistenceAdapterTest, so both share one context and one MySQL container.
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClubPersistenceAdapter.class, CourtPersistenceAdapter.class})
class CourtPersistenceAdapterTest {

    private static final CourtPricing PRICING = new CourtPricing(
            Money.euros(new BigDecimal("18.00")), Money.euros(new BigDecimal("28.50")));

    @Autowired
    private CourtPersistenceAdapter adapter;

    @Autowired
    private ClubPersistenceAdapter clubs;

    @Autowired
    private TestEntityManager entityManager;

    private ClubId north;
    private ClubId south;

    @BeforeEach
    void storeTheClubs() {
        OpeningHours hours = new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0));
        north = clubs.save(Club.create("Norte", "C/ Mayor 1", hours, List.of())).getId();
        south = clubs.save(Club.create("Sur", "C/ Menor 2", hours, List.of())).getId();
    }

    private static Court court(ClubId clubId, String name) {
        return Court.create(clubId, name, Sport.PADEL, Duration.ofMinutes(90), PRICING);
    }

    // Flush and clear so the next read hits MySQL, not the persistence context cache.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndFindsByIdWithEveryField() {
        Court court = court(north, "Pista 1");

        adapter.save(court);
        flushAndClear();

        assertThat(adapter.findById(court.getId()).orElseThrow()).usingRecursiveComparison().isEqualTo(court);
    }

    @Test
    void savingADeactivatedCourtUpdatesItsRow() {
        Court court = adapter.save(court(north, "Pista 1"));
        flushAndClear();

        court.deactivate();
        adapter.save(court);
        flushAndClear();

        assertThat(adapter.findByClub(north)).singleElement().usingRecursiveComparison().isEqualTo(court);
    }

    @Test
    void listsOnlyTheCourtsOfThatClubSortedByName() {
        adapter.save(court(north, "Pista 2"));
        adapter.save(court(north, "Pista 1"));
        adapter.save(court(south, "Pista 3"));
        flushAndClear();

        assertThat(adapter.findByClub(north)).extracting(Court::getName).containsExactly("Pista 1", "Pista 2");
    }

    @Test
    void theNameIsUniqueOnlyWithinTheClub() {
        adapter.save(court(north, "Pista 1"));
        adapter.save(court(south, "Pista 1"));

        assertThatThrownBy(() -> adapter.save(court(north, "Pista 1")))
                .isInstanceOf(CourtNameAlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("code", "COURT_NAME_ALREADY_EXISTS");
    }
}
