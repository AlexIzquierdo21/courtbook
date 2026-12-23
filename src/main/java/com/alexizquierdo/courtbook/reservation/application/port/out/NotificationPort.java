package com.alexizquierdo.courtbook.reservation.application.port.out;

import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;

public interface NotificationPort {

    void reservationConfirmed(Reservation reservation);

    void reservationCancelled(Reservation reservation);
}
