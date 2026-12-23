package com.alexizquierdo.courtbook.reservation.infrastructure.notification;

import com.alexizquierdo.courtbook.reservation.application.port.out.NotificationPort;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Fake adapter for phase 1 (doc 01): until there is real email, the notifications only reach the log.
public class LoggingNotificationAdapter implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationAdapter.class);

    @Override
    public void reservationConfirmed(Reservation reservation) {
        log.info("Reservation {} confirmed for user {}: court {} at {}", reservation.getId(), reservation.getUserId(),
                reservation.getCourtId(), reservation.getSlot().start());
    }

    @Override
    public void reservationCancelled(Reservation reservation) {
        log.info("Reservation {} cancelled for user {}: penalty {} EUR", reservation.getId(), reservation.getUserId(),
                reservation.getPenalty().amount());
    }
}
