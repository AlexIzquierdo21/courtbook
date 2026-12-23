package com.alexizquierdo.courtbook.reservation.application.usecase;

import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetReservationQuery;
import com.alexizquierdo.courtbook.reservation.application.port.out.NotificationPort;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;

public class CancelReservationService implements CancelReservationUseCase {

    private static final System.Logger LOG = System.getLogger(CancelReservationService.class.getName());

    private final GetReservationQuery getReservationQuery;
    private final ReservationRepository reservationRepository;
    private final NotificationPort notificationPort;
    private final ClockPort clockPort;
    private final CancellationPolicy cancellationPolicy;

    public CancelReservationService(GetReservationQuery getReservationQuery,
                                    ReservationRepository reservationRepository, NotificationPort notificationPort,
                                    ClockPort clockPort, CancellationPolicy cancellationPolicy) {
        this.getReservationQuery = getReservationQuery;
        this.reservationRepository = reservationRepository;
        this.notificationPort = notificationPort;
        this.clockPort = clockPort;
        this.cancellationPolicy = cancellationPolicy;
    }

    // GetReservationQuery already hides other users' reservations: nobody can cancel what they cannot see (R6)
    @Override
    public Reservation cancelReservation(CancelReservationCommand command) {
        Reservation reservation = getReservationQuery.getReservationById(command.userId(), command.reservationId());
        reservation.cancel(clockPort.now(), cancellationPolicy);
        Reservation cancelled = reservationRepository.save(reservation);
        notifyCancelled(cancelled);
        return cancelled;
    }

    // The cancellation is already saved: a notification that fails must not undo it (R8)
    private void notifyCancelled(Reservation reservation) {
        try {
            notificationPort.reservationCancelled(reservation);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Could not notify cancelled reservation " + reservation.getId(), e);
        }
    }
}
