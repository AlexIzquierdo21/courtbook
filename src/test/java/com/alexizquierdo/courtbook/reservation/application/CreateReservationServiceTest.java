package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.club.application.InMemoryClubRepository;
import com.alexizquierdo.courtbook.club.application.InMemoryCourtRepository;
import com.alexizquierdo.courtbook.club.application.usecase.GetClubService;
import com.alexizquierdo.courtbook.club.application.usecase.GetCourtService;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.exception.InvalidSlotException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.out.BookingQuotaLock;
import com.alexizquierdo.courtbook.reservation.application.usecase.CreateReservationService;
import com.alexizquierdo.courtbook.reservation.domain.exception.BookingTooFarInAdvanceException;
import com.alexizquierdo.courtbook.reservation.domain.exception.CourtInactiveException;
import com.alexizquierdo.courtbook.reservation.domain.exception.MaxActiveReservationsException;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotAlreadyBookedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotInPastException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.application.InMemoryUserRepository;
import com.alexizquierdo.courtbook.user.application.usecase.GetUserService;
import com.alexizquierdo.courtbook.user.domain.exception.UserNotFoundException;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Club open 08:00-23:00 with 90-minute slots: 08:00, 09:30, 11:00, 12:30, 14:00, 15:30, 17:00, 18:30, 20:00 and 21:30.
class CreateReservationServiceTest {

    // A Tuesday
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 17, 10, 0);
    private static final LocalDateTime TOMORROW = LocalDateTime.of(2026, 11, 18, 11, 0);
    private static final Duration NINETY = Duration.ofMinutes(90);
    private static final Money OFF_PEAK = Money.euros(new BigDecimal("18.00"));
    private static final Money PEAK = Money.euros(new BigDecimal("28.00"));
    // Values of D4, D5 and D6
    private static final BookingRules RULES = new BookingRules(3, 14, Duration.ofHours(24), 50);

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryClubRepository clubs = new InMemoryClubRepository();
    private final InMemoryCourtRepository courts = new InMemoryCourtRepository();
    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final SpyNotificationPort notifications = new SpyNotificationPort();
    private BookingQuotaLock quotaLock = userId -> { };
    private LocalDateTime now = NOW;

    private final UserId player = user("ana@x.com");
    private final UserId otherPlayer = user("eva@x.com");
    private final ClubId club = clubs.save(Club.create("Norte", "C/ Mayor 1",
            new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0)),
            List.of(new PeakWindow(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                    LocalTime.of(18, 0), LocalTime.of(22, 0))))).getId();
    private final CourtId court = court("Pista 1");

    private UserId user(String email) {
        return users.save(User.create("Ana", "López", Email.of(email), new PasswordHash("hashed:user"))).getId();
    }

    private CourtId court(String name) {
        return courts.save(Court.create(club, name, Sport.PADEL, NINETY, new CourtPricing(OFF_PEAK, PEAK))).getId();
    }

    private Reservation book(UserId user, CourtId court, LocalDateTime start) {
        return new CreateReservationService(new GetUserService(users), new GetCourtService(courts),
                new GetClubService(clubs), reservations, quotaLock, notifications, () -> now, RULES)
                .createReservation(new CreateReservationCommand(user, court, start));
    }

    private Reservation existing(UserId user, CourtId court, LocalDateTime start) {
        return reservations.save(Reservation.create(
                court, user, new TimeSlot(start, start.plus(NINETY)), OFF_PEAK, NOW.minusDays(1)));
    }

    private void cancel(Reservation reservation) {
        reservation.cancel(now, new CancellationPolicy(RULES));
        reservations.save(reservation);
    }

    @Test
    void booksAFreeSlotAndNotifiesOnce() {
        Reservation reservation = book(player, court, TOMORROW);

        assertThat(reservation.getUserId()).isEqualTo(player);
        assertThat(reservation.getCourtId()).isEqualTo(court);
        assertThat(reservation.getSlot()).isEqualTo(new TimeSlot(TOMORROW, TOMORROW.plusMinutes(90)));
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservation.getCreatedAt()).isEqualTo(NOW);
        assertThat(reservations.findAll()).containsExactly(reservation);
        assertThat(notifications.confirmed()).containsExactly(reservation);
    }

    @ParameterizedTest
    @CsvSource({"2026-11-18T17:00, 18.00", "2026-11-18T18:30, 28.00"})
    void thePriceDependsOnTheStart(LocalDateTime start, BigDecimal price) {
        assertThat(book(player, court, start).getPrice()).isEqualTo(Money.euros(price));
    }

    @Test
    void anUnknownUserOrCourtIsNotFound() {
        assertThatThrownBy(() -> book(UserId.generate(), court, TOMORROW)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> book(player, CourtId.generate(), TOMORROW)).isInstanceOf(CourtNotFoundException.class);
    }

    // R1: not aligned, before opening and after the last slot. The rest of R1 is in SlotCalendarTest.
    @ParameterizedTest
    @ValueSource(strings = {"2026-11-18T08:15", "2026-11-18T06:30", "2026-11-18T23:00"})
    void onlyTheSlotsOfTheCourtCanBeBooked(LocalDateTime start) {
        assertThatThrownBy(() -> book(player, court, start))
                .isInstanceOf(InvalidSlotException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_SLOT");
    }

    // R2
    @Test
    void aBookedSlotCannotBeBookedAgain() {
        existing(otherPlayer, court, TOMORROW);

        assertThatThrownBy(() -> book(player, court, TOMORROW))
                .isInstanceOf(SlotAlreadyBookedException.class)
                .hasFieldOrPropertyWithValue("code", "SLOT_ALREADY_BOOKED");
        assertThat(reservations.findByUser(player)).isEmpty();
    }

    @Test
    void aCancelledSlotCanBeBookedAgain() {
        cancel(existing(otherPlayer, court, TOMORROW));

        assertThat(book(player, court, TOMORROW).getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void theSameTimeOnAnotherCourtAndTheNextSlotAreFree() {
        existing(otherPlayer, court, TOMORROW);

        assertThat(book(player, court("Pista 2"), TOMORROW)).isNotNull();
        assertThat(book(player, court, TOMORROW.plusMinutes(90))).isNotNull();
    }

    // R3: the 11:00 slot of today, seen just before, at and after its start
    @Test
    void aSlotCanOnlyBeBookedBeforeItStarts() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 17, 11, 0);

        for (LocalDateTime tooLate : List.of(start, start.plusMinutes(1))) {
            now = tooLate;
            assertThatThrownBy(() -> book(player, court, start))
                    .isInstanceOf(SlotInPastException.class)
                    .hasFieldOrPropertyWithValue("code", "SLOT_IN_PAST");
        }
        now = start.minusMinutes(1);
        assertThat(book(player, court, start)).isNotNull();
    }

    // R3: counted in days, so the last slot of day 14 is allowed although it is more than 14 x 24 hours away
    @Test
    void aSlotCanBeBookedUpTo14DaysInAdvance() {
        assertThat(book(player, court, LocalDateTime.of(2026, 12, 1, 21, 30))).isNotNull();
        // The last date that Java can hold too: a slot that starts there has no end
        for (LocalDateTime tooFar : List.of(LocalDateTime.of(2026, 12, 2, 8, 0), LocalDateTime.MAX)) {
            assertThatThrownBy(() -> book(player, court, tooFar))
                    .isInstanceOf(BookingTooFarInAdvanceException.class)
                    .hasFieldOrPropertyWithValue("code", "BOOKING_TOO_FAR_IN_ADVANCE");
        }
    }

    @Test
    void anInactiveCourtCannotBeBooked() {
        Court inactive = courts.findById(court).orElseThrow();
        inactive.deactivate();
        courts.save(inactive);

        assertThatThrownBy(() -> book(player, court, TOMORROW))
                .isInstanceOf(CourtInactiveException.class)
                .hasFieldOrPropertyWithValue("code", "COURT_INACTIVE");
    }

    // R4: the third is fine and the fourth is not. Those of other users do not count.
    @Test
    void aUserCanHave3ActiveReservations() {
        existing(otherPlayer, court, TOMORROW.minusMinutes(90));
        existing(player, court, TOMORROW);
        existing(player, court, TOMORROW.plusDays(1));

        assertThat(book(player, court, TOMORROW.plusDays(2))).isNotNull();
        assertThatThrownBy(() -> book(player, court, TOMORROW.plusDays(3)))
                .isInstanceOf(MaxActiveReservationsException.class)
                .hasFieldOrPropertyWithValue("code", "MAX_ACTIVE_RESERVATIONS");
    }

    @ParameterizedTest(name = "started {0} ago")
    @ValueSource(strings = {"P1D", "PT10M"})
    void reservationsThatHaveStartedDoNotCount(Duration ago) {
        existing(player, court, NOW.minus(ago));
        existing(player, court, TOMORROW);
        existing(player, court, TOMORROW.plusDays(1));

        assertThat(book(player, court, TOMORROW.plusDays(2))).isNotNull();
    }

    @Test
    void cancellingOneOf3MakesRoomForAnother() {
        Reservation first = existing(player, court, TOMORROW);
        existing(player, court, TOMORROW.plusDays(1));
        existing(player, court, TOMORROW.plusDays(2));
        cancel(first);

        assertThat(book(player, court, TOMORROW.plusDays(3))).isNotNull();
    }

    // Another booking of the same user finishes just before the lock is granted: it has to be counted
    @Test
    void theQuotaIsLockedBeforeCounting() {
        existing(player, court, TOMORROW);
        existing(player, court, TOMORROW.plusDays(1));
        quotaLock = userId -> existing(userId, court, TOMORROW.plusDays(2));

        assertThatThrownBy(() -> book(player, court, TOMORROW.plusDays(3)))
                .isInstanceOf(MaxActiveReservationsException.class);
    }

    // R8
    @Test
    void aFailedBookingNotifiesNothing() {
        existing(otherPlayer, court, TOMORROW);

        assertThatThrownBy(() -> book(player, court, TOMORROW)).isInstanceOf(SlotAlreadyBookedException.class);
        assertThat(notifications.confirmed()).isEmpty();
    }

    @Test
    void theReservationStaysWhenTheNotificationFails() {
        notifications.breakDown();

        Reservation reservation = book(player, court, TOMORROW);

        assertThat(reservations.findAll()).containsExactly(reservation);
    }
}
