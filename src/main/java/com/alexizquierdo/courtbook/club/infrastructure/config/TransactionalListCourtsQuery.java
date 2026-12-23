package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.ListCourtsQuery;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

class TransactionalListCourtsQuery implements ListCourtsQuery {

    private final ListCourtsQuery delegate;
    private final TransactionTemplate tx;

    TransactionalListCourtsQuery(ListCourtsQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public List<Court> listCourts(ClubId clubId) {
        return tx.execute(status -> delegate.listCourts(clubId));
    }
}
