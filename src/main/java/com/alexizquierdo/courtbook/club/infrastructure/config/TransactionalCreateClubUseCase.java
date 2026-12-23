package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubCommand;
import com.alexizquierdo.courtbook.club.application.port.in.CreateClubUseCase;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalCreateClubUseCase implements CreateClubUseCase {

    private final CreateClubUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalCreateClubUseCase(CreateClubUseCase delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public Club createClub(CreateClubCommand command) {
        return tx.execute(status -> delegate.createClub(command));
    }
}
