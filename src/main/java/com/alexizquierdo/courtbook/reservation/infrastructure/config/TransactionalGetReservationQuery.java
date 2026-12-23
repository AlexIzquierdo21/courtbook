package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.reservation.application.port.in.GetReservationQuery;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalGetReservationQuery implements GetReservationQuery {

    private final GetReservationQuery delegate;
    private final TransactionTemplate tx;

    TransactionalGetReservationQuery(GetReservationQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public Reservation getReservationById(UserId userId, ReservationId reservationId) {
        return tx.execute(status -> delegate.getReservationById(userId, reservationId));
    }
}
