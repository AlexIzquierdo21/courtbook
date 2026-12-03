package com.alexizquierdo.courtbook.user.infrastructure.config;

import com.alexizquierdo.courtbook.user.application.port.in.AcceptAdminInvitationUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptInvitationCommand;
import com.alexizquierdo.courtbook.user.domain.model.User;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// User and invitation are saved in the same transaction (doc 02).
class TransactionalAcceptAdminInvitationUseCase implements AcceptAdminInvitationUseCase {

    private final AcceptAdminInvitationUseCase delegate;
    private final TransactionTemplate tx;

    TransactionalAcceptAdminInvitationUseCase(AcceptAdminInvitationUseCase delegate,
                                              PlatformTransactionManager txManager) {
        this.delegate = delegate;
        this.tx = new TransactionTemplate(txManager);
    }

    @Override
    public User acceptInvitation(AcceptInvitationCommand command) {
        return tx.execute(status -> delegate.acceptInvitation(command));
    }
}
