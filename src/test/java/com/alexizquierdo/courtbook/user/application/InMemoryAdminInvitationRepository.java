package com.alexizquierdo.courtbook.user.application;

import com.alexizquierdo.courtbook.user.application.port.out.AdminInvitationRepository;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Stores copies, like a database: a change that is never saved (e.g. accept() then a failure) is not seen.
public class InMemoryAdminInvitationRepository implements AdminInvitationRepository {

    private final Map<InvitationId, AdminInvitation> invitations = new HashMap<>();

    @Override
    public AdminInvitation save(AdminInvitation invitation) {
        invitations.put(invitation.getId(), copy(invitation));
        return invitation;
    }

    @Override
    public Optional<AdminInvitation> findByTokenHash(InvitationTokenHash tokenHash) {
        return invitations.values().stream()
                .filter(i -> i.getTokenHash().equals(tokenHash))
                .findFirst()
                .map(InMemoryAdminInvitationRepository::copy);
    }

    @Override
    public Optional<AdminInvitation> findPendingByEmail(Email email) {
        return invitations.values().stream()
                .filter(i -> i.getEmail().equals(email) && i.getStatus() == InvitationStatus.PENDING)
                .findFirst()
                .map(InMemoryAdminInvitationRepository::copy);
    }

    public List<AdminInvitation> findAll() {
        return invitations.values().stream().map(InMemoryAdminInvitationRepository::copy).toList();
    }

    private static AdminInvitation copy(AdminInvitation i) {
        return AdminInvitation.restore(i.getId(), i.getEmail(), i.getTokenHash(), i.getInvitedBy(),
                i.getCreatedAt(), i.getExpiresAt(), i.getStatus(), i.getAcceptedAt(), i.getVersion());
    }
}
