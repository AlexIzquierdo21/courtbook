package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.GetCourtQuery;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalGetCourtQuery implements GetCourtQuery {

    private final GetCourtQuery delegate;
    private final TransactionTemplate tx;

    TransactionalGetCourtQuery(GetCourtQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public Court getCourtById(CourtId courtId) {
        return tx.execute(status -> delegate.getCourtById(courtId));
    }
}
