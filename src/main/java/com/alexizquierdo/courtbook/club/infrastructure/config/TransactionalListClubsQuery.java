package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.ListClubsQuery;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

class TransactionalListClubsQuery implements ListClubsQuery {

    private final ListClubsQuery delegate;
    private final TransactionTemplate tx;

    TransactionalListClubsQuery(ListClubsQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public List<Club> listClubs() {
        return tx.execute(status -> delegate.listClubs());
    }
}
