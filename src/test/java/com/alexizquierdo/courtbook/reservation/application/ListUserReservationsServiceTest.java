package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.ReservationFilter;
import com.alexizquierdo.courtbook.reservation.application.usecase.ListUserReservationsService;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListUserReservationsServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 17, 10, 0);

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final ListUserReservationsService service =
            new ListUserReservationsService(new GetUserService(users), reservations, () -> NOW);

    private final UserId player = users.save(User.create(
            "Ana", "López", Email.of("ana@x.com"), new PasswordHash("hashed:user"))).getId();

    private Reservation reservation(UserId user, LocalDateTime start) {
        return reservations.save(Reservation.create(CourtId.generate(), user,
                new TimeSlot(start, start.plusMinutes(90)), Money.euros(new BigDecimal("18.00")), NOW.minusDays(3)));
    }

    @Test
    void activeOnesComeNextFirstAndAllOfThemLatestFirst() {
        Reservation nextWeek = reservation(player, NOW.plusDays(7));
        Reservation tomorrow = reservation(player, NOW.plusDays(1));
        Reservation yesterday = reservation(player, NOW.minusDays(1));
        Reservation cancelled = reservation(player, NOW.plusDays(3));
        cancelled.cancel(NOW, new CancellationPolicy(new BookingRules(3, 14, Duration.ofHours(24), 50)));
        reservations.save(cancelled);
        reservation(UserId.generate(), NOW.plusDays(2));

        assertThat(service.listUserReservations(player, ReservationFilter.ACTIVE)).containsExactly(tomorrow, nextWeek);
        assertThat(service.listUserReservations(player, ReservationFilter.ALL))
                .containsExactly(nextWeek, cancelled, tomorrow, yesterday);
    }

    @Test
    void anUnknownUserIsNotFound() {
        assertThatThrownBy(() -> service.listUserReservations(UserId.generate(), ReservationFilter.ALL))
                .isInstanceOf(UserNotFoundException.class);
    }
}
