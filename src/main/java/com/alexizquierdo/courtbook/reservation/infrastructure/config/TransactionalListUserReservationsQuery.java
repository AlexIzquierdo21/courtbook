package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.reservation.application.port.in.ListUserReservationsQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ReservationFilter;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

class TransactionalListUserReservationsQuery implements ListUserReservationsQuery {

    private final ListUserReservationsQuery delegate;
    private final TransactionTemplate tx;

    TransactionalListUserReservationsQuery(ListUserReservationsQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public List<Reservation> listUserReservations(UserId userId, ReservationFilter filter) {
        return tx.execute(status -> delegate.listUserReservations(userId, filter));
    }
}
