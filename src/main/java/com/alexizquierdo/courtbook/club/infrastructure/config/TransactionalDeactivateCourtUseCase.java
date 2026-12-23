package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtUseCase;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalDeactivateCourtUseCase implements DeactivateCourtUseCase {

    private final DeactivateCourtUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalDeactivateCourtUseCase(DeactivateCourtUseCase delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public Court deactivateCourt(DeactivateCourtCommand command) {
        return tx.execute(status -> delegate.deactivateCourt(command));
    }
}
