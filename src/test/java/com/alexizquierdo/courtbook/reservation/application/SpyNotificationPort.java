package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.reservation.application.port.out.NotificationPort;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;

import java.util.ArrayList;
import java.util.List;

class SpyNotificationPort implements NotificationPort {

    private final List<Reservation> confirmed = new ArrayList<>();
    private final List<Reservation> cancelled = new ArrayList<>();
    private boolean broken;

    @Override
    public void reservationConfirmed(Reservation reservation) {
        send(confirmed, reservation);
    }

    @Override
    public void reservationCancelled(Reservation reservation) {
        send(cancelled, reservation);
    }

    void breakDown() {
        broken = true;
    }

    List<Reservation> confirmed() {
        return confirmed;
    }

    List<Reservation> cancelled() {
        return cancelled;
    }

    private void send(List<Reservation> sent, Reservation reservation) {
        if (broken) {
            throw new IllegalStateException("Notification service is down");
        }
        sent.add(reservation);
    }
}
