package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.club.application.InMemoryClubRepository;
import com.alexizquierdo.courtbook.club.application.InMemoryCourtRepository;
import com.alexizquierdo.courtbook.club.application.usecase.GetClubService;
import com.alexizquierdo.courtbook.club.application.usecase.GetCourtService;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.SlotAvailability;
import com.alexizquierdo.courtbook.reservation.application.usecase.GetAvailabilityService;
import com.alexizquierdo.courtbook.reservation.domain.exception.BookingTooFarInAdvanceException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Club open 09:00-13:00 with 60-minute slots: 09:00, 10:00, 11:00 and 12:00. Peak time from 11:00 on Wednesdays.
class GetAvailabilityServiceTest {

    // 2026-11-17 is a Tuesday. The 10:00 slot starts right now.
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 17, 10, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();
    private static final LocalDate TOMORROW = TODAY.plusDays(1);
    private static final Money OFF_PEAK = Money.euros(new BigDecimal("12.00"));
    private static final Money PEAK = Money.euros(new BigDecimal("16.00"));
    private static final BookingRules RULES = new BookingRules(3, 14, Duration.ofHours(24), 50);

    private final InMemoryClubRepository clubs = new InMemoryClubRepository();
    private final InMemoryCourtRepository courts = new InMemoryCourtRepository();
    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final GetAvailabilityService service = new GetAvailabilityService(
            new GetCourtService(courts), new GetClubService(clubs), reservations, () -> NOW, RULES);

    private final Club club = clubs.save(Club.create("Norte", "C/ Mayor 1",
            new OpeningHours(LocalTime.of(9, 0), LocalTime.of(13, 0)),
            List.of(new PeakWindow(Set.of(DayOfWeek.WEDNESDAY), LocalTime.of(11, 0), LocalTime.of(13, 0)))));
    private final Court court = courts.save(Court.create(
            club.getId(), "Pista 1", Sport.TENNIS, Duration.ofMinutes(60), new CourtPricing(OFF_PEAK, PEAK)));

    private static TimeSlot slot(LocalDate day, int hour) {
        LocalDateTime start = day.atTime(hour, 0);
        return new TimeSlot(start, start.plusMinutes(60));
    }

    private Reservation reservation(CourtId courtId, TimeSlot slot) {
        return reservations.save(Reservation.create(courtId, UserId.generate(), slot, OFF_PEAK, NOW.minusDays(1)));
    }

    private List<Integer> freeHours(LocalDate day) {
        return service.getAvailability(court.getId(), day).stream()
                .filter(SlotAvailability::free)
                .map(availability -> availability.slot().start().getHour())
                .toList();
    }

    @Test
    void listsEverySlotOfTheDayWithItsPrice() {
        reservation(court.getId(), slot(TOMORROW, 12));

        assertThat(service.getAvailability(court.getId(), TOMORROW)).containsExactly(
                new SlotAvailability(slot(TOMORROW, 9), true, OFF_PEAK, false),
                new SlotAvailability(slot(TOMORROW, 10), true, OFF_PEAK, false),
                new SlotAvailability(slot(TOMORROW, 11), true, PEAK, true),
                new SlotAvailability(slot(TOMORROW, 12), false, PEAK, true));
    }

    // R6: cancelling frees the slot. It is one of today, whose bookings count too, unlike those of past days.
    @Test
    void aBookedSlotIsFreeAgainOnceCancelled() {
        Reservation reservation = reservation(court.getId(), slot(TODAY, 12));
        assertThat(freeHours(TODAY)).containsExactly(11);

        reservation.cancel(NOW, new CancellationPolicy(RULES));
        reservations.save(reservation);

        assertThat(freeHours(TODAY)).containsExactly(11, 12);
    }

    @Test
    void reservationsOfOtherCourtsAndDaysDoNotCount() {
        reservation(CourtId.generate(), slot(TOMORROW, 9));
        reservation(court.getId(), slot(TOMORROW.plusDays(1), 9));

        assertThat(freeHours(TOMORROW)).containsExactly(9, 10, 11, 12);
    }

    // The same limit as when booking: a slot that starts right now is no longer free
    @Test
    void slotsThatHaveStartedAreNotFree() {
        assertThat(freeHours(TODAY)).containsExactly(11, 12);
        assertThat(service.getAvailability(court.getId(), TODAY.minusDays(1))).hasSize(4);
        assertThat(freeHours(TODAY.minusDays(1))).isEmpty();
    }

    @Test
    void aCourtThatIsInactiveHasNoFreeSlots() {
        court.deactivate();
        courts.save(court);

        assertThat(service.getAvailability(court.getId(), TOMORROW)).hasSize(4);
        assertThat(freeHours(TOMORROW)).isEmpty();
    }

    @Test
    void looksUpTo14DaysAhead() {
        assertThat(freeHours(TODAY.plusDays(14))).hasSize(4);
        assertThatThrownBy(() -> freeHours(TODAY.plusDays(15)))
                .isInstanceOf(BookingTooFarInAdvanceException.class);
    }

    @Test
    void anUnknownCourtIsNotFound() {
        assertThatThrownBy(() -> service.getAvailability(CourtId.generate(), TOMORROW))
                .isInstanceOf(CourtNotFoundException.class);
    }
}
