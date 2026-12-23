package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalGetClubQuery implements GetClubQuery {

    private final GetClubQuery delegate;
    private final TransactionTemplate tx;

    TransactionalGetClubQuery(GetClubQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public Club getClubById(ClubId clubId) {
        return tx.execute(status -> delegate.getClubById(clubId));
    }
}
