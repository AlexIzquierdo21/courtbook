package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationUseCase;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalCancelReservationUseCase implements CancelReservationUseCase {

    private final CancelReservationUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalCancelReservationUseCase(CancelReservationUseCase delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public Reservation cancelReservation(CancelReservationCommand command) {
        return tx.execute(status -> delegate.cancelReservation(command));
    }
}
