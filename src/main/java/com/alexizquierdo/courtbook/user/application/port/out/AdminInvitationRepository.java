package com.alexizquierdo.courtbook.user.application.port.out;

import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;

import java.util.Optional;

public interface AdminInvitationRepository {

    AdminInvitation save(AdminInvitation adminInvitation);

    Optional<AdminInvitation> findByTokenHash(InvitationTokenHash tokenHash);

    Optional<AdminInvitation> findPendingByEmail(Email email);
}
