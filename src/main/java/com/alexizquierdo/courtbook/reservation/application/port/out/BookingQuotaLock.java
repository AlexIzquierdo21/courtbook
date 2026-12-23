package com.alexizquierdo.courtbook.reservation.application.port.out;

import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

// Two bookings of one user at the same time would count the same active reservations and both pass.
// Holding this lock, one of them fails (R4, doc 03).
public interface BookingQuotaLock {

    void acquire(UserId userId);
}
