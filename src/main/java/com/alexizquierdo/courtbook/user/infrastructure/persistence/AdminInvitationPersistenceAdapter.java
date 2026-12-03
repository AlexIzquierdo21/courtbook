package com.alexizquierdo.courtbook.user.infrastructure.persistence;

import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.user.application.port.out.AdminInvitationRepository;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Optional;

public class AdminInvitationPersistenceAdapter implements AdminInvitationRepository {

    // Name of the constraint in V2__create_admin_invitation.sql.
    private static final String PENDING_EMAIL_UNIQUE_KEY = "uk_admin_invitation_pending_email";

    private final SpringDataAdminInvitationRepository repository;

    public AdminInvitationPersistenceAdapter(SpringDataAdminInvitationRepository repository) {
        this.repository = repository;
    }

    // Flushes so both races are lost here, not at commit, as CONCURRENT_MODIFICATION (409, doc 03):
    // two acceptances of one token (the @Version update) and two first invitations to one email (the unique key).
    @Override
    public AdminInvitation save(AdminInvitation invitation) {
        try {
            return AdminInvitationEntityMapper.toDomain(
                    repository.saveAndFlush(AdminInvitationEntityMapper.toEntity(invitation)));
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentModificationException();
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains(PENDING_EMAIL_UNIQUE_KEY)) {
                throw new ConcurrentModificationException();
            }
            throw e;
        }
    }

    @Override
    public Optional<AdminInvitation> findByTokenHash(InvitationTokenHash tokenHash) {
        return repository.findByTokenHash(tokenHash.value()).map(AdminInvitationEntityMapper::toDomain);
    }

    @Override
    public Optional<AdminInvitation> findPendingByEmail(Email email) {
        return repository.findByEmailAndStatus(email.value(), InvitationStatus.PENDING)
                .map(AdminInvitationEntityMapper::toDomain);
    }
}
