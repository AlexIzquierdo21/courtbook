package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationUseCase;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalCreateReservationUseCase implements CreateReservationUseCase {

    private final CreateReservationUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalCreateReservationUseCase(CreateReservationUseCase delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public Reservation createReservation(CreateReservationCommand command) {
        return tx.execute(status -> delegate.createReservation(command));
    }
}
