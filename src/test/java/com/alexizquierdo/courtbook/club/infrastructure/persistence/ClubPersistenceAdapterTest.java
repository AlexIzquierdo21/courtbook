package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNameAlreadyExistsException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Same @Import as CourtPersistenceAdapterTest, so both share one context and one MySQL container.
@DataJpaTest
@Import({TestcontainersConfiguration.class, ClubPersistenceAdapter.class, CourtPersistenceAdapter.class})
class ClubPersistenceAdapterTest {

    private static final OpeningHours HOURS = new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0));
    private static final PeakWindow WEEKDAY_EVENINGS = new PeakWindow(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime.of(18, 0), LocalTime.of(22, 0));
    private static final PeakWindow WEEKEND_MORNINGS = new PeakWindow(
            EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), LocalTime.of(9, 0), LocalTime.of(14, 0));

    @Autowired
    private ClubPersistenceAdapter adapter;

    @Autowired
    private TestEntityManager entityManager;

    private Club save(String name, PeakWindow... windows) {
        return adapter.save(Club.create(name, "C/ Mayor 1, Madrid", HOURS, List.of(windows)));
    }

    // Flush and clear so the next read hits MySQL, not the persistence context cache.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndFindsAClubWithItsPeakWindows() {
        Club club = Club.create("Pádel Norte", "C/ Mayor 1, Madrid", HOURS, List.of(WEEKDAY_EVENINGS, WEEKEND_MORNINGS));

        adapter.save(club);
        flushAndClear();

        assertThat(adapter.findById(club.getId()).orElseThrow()).usingRecursiveComparison().isEqualTo(club);
    }

    // Read with plain SQL: a time zone shift would cancel itself out when writing and reading through Hibernate.
    @Test
    void storesOneRowPerDayWithTheHoursUnchanged() {
        save("Pádel Norte", WEEKEND_MORNINGS);
        flushAndClear();

        List<?> rows = entityManager.getEntityManager().createNativeQuery("""
                SELECT CONCAT_WS(' ', opens_at, closes_at, day_of_week, from_time, to_time)
                FROM club JOIN peak_window ON peak_window.club_id = club.id ORDER BY day_of_week
                """, String.class).getResultList();
        assertThat(rows).isEqualTo(List.of(
                "08:00:00 23:00:00 SATURDAY 09:00:00 14:00:00",
                "08:00:00 23:00:00 SUNDAY 09:00:00 14:00:00"));
    }

    @Test
    void listsEveryClubOnceSortedByNameWithItsWindows() {
        save("Sur");
        save("Norte", WEEKDAY_EVENINGS, WEEKEND_MORNINGS);
        flushAndClear();

        List<Club> clubs = adapter.findAll();

        assertThat(clubs).extracting(Club::getName).containsExactly("Norte", "Sur");
        assertThat(clubs.getFirst().getPeakWindows()).containsExactly(WEEKDAY_EVENINGS, WEEKEND_MORNINGS);
        assertThat(clubs.getLast().getPeakWindows()).isEmpty();
    }

    // The collation of the column ignores case and accents.
    @Test
    void rejectsARepeatedName() {
        save("Pádel Norte");

        assertThatThrownBy(() -> save("padel norte")).isInstanceOf(ClubNameAlreadyExistsException.class);
    }
}
