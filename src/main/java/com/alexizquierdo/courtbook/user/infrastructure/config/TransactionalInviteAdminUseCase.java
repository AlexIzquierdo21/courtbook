package com.alexizquierdo.courtbook.user.infrastructure.config;

import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminCommand;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminUseCase;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TransactionalInviteAdminUseCase implements InviteAdminUseCase {

    private final InviteAdminUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalInviteAdminUseCase(InviteAdminUseCase delegate, PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public AdminInvitation inviteAdmin(InviteAdminCommand command) {
        return tx.execute(status -> delegate.inviteAdmin(command));
    }
}
