package com.alexizquierdo.courtbook.reservation.application.usecase;

import com.alexizquierdo.courtbook.reservation.application.port.in.ListUserReservationsQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ReservationFilter;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class ListUserReservationsService implements ListUserReservationsQuery {

    private final GetUserQuery getUserQuery;
    private final ReservationRepository reservationRepository;
    private final ClockPort clockPort;

    public ListUserReservationsService(GetUserQuery getUserQuery, ReservationRepository reservationRepository,
                                       ClockPort clockPort) {
        this.getUserQuery = getUserQuery;
        this.reservationRepository = reservationRepository;
        this.clockPort = clockPort;
    }

    // Active ones: the next first. All of them: the latest first (doc 04).
    @Override
    public List<Reservation> listUserReservations(UserId userId, ReservationFilter filter) {
        // An unknown user is a 404, not an empty list
        getUserQuery.getUserById(userId);
        LocalDateTime now = clockPort.now();
        Comparator<Reservation> byStart = Comparator.comparing(reservation -> reservation.getSlot().start());
        Stream<Reservation> reservations = reservationRepository.findByUser(userId).stream();
        return switch (filter) {
            case ACTIVE -> reservations.filter(reservation -> reservation.isActive(now)).sorted(byStart).toList();
            case ALL -> reservations.sorted(byStart.reversed()).toList();
        };
    }
}
