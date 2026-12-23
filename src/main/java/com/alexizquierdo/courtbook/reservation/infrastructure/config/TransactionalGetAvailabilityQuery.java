package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetAvailabilityQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.SlotAvailability;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;

class TransactionalGetAvailabilityQuery implements GetAvailabilityQuery {

    private final GetAvailabilityQuery delegate;
    private final TransactionTemplate tx;

    TransactionalGetAvailabilityQuery(GetAvailabilityQuery delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setReadOnly(true);
    }

    @Override
    public List<SlotAvailability> getAvailability(CourtId courtId, LocalDate date) {
        return tx.execute(status -> delegate.getAvailability(courtId, date));
    }
}
