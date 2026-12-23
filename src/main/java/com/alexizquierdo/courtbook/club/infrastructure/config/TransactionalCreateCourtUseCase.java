package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtUseCase;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalCreateCourtUseCase implements CreateCourtUseCase {

    private final CreateCourtUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalCreateCourtUseCase(CreateCourtUseCase delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public Court createCourt(CreateCourtCommand command) {
        return tx.execute(status -> delegate.createCourt(command));
    }
}
