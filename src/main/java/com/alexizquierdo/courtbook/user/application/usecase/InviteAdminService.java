package com.alexizquierdo.courtbook.user.application.usecase;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminCommand;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminUseCase;
import com.alexizquierdo.courtbook.user.application.port.out.AdminInvitationRepository;
import com.alexizquierdo.courtbook.user.application.port.out.InvitationNotifier;
import com.alexizquierdo.courtbook.user.application.port.out.InvitationTokenGenerator;
import com.alexizquierdo.courtbook.user.application.port.out.UserRepository;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.exception.EmailAlreadyRegisteredException;
import com.alexizquierdo.courtbook.user.domain.exception.UserNotFoundException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.Duration;

public class InviteAdminService implements InviteAdminUseCase {

    private final UserRepository userRepository;
    private final AdminInvitationRepository adminInvitationRepository;
    private final InvitationTokenGenerator invitationTokenGenerator;
    private final InvitationNotifier invitationNotifier;
    private final ClockPort clockPort;
    private final Duration ttl;

    public InviteAdminService(UserRepository userRepository, AdminInvitationRepository adminInvitationRepository, InvitationTokenGenerator invitationTokenGenerator, InvitationNotifier invitationNotifier, ClockPort clockPort, Duration ttl) {
        this.userRepository = userRepository;
        this.adminInvitationRepository = adminInvitationRepository;
        this.invitationTokenGenerator = invitationTokenGenerator;
        this.invitationNotifier = invitationNotifier;
        this.clockPort = clockPort;
        this.ttl = ttl;
    }

    @Override
    public AdminInvitation inviteAdmin(InviteAdminCommand command) {
        User requester = userRepository.findById(command.requesterId())
                .orElseThrow(() -> new UserNotFoundException(command.requesterId()));
        // Checked before the email: a PLAYER must not learn which emails are registered in the system (R9).
        if (!requester.isAdmin()) {
            throw new AdminRequiredException();
        }

        Email email = Email.of(command.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        adminInvitationRepository.findPendingByEmail(email).ifPresent(previous -> {
            previous.revoke();
            adminInvitationRepository.save(previous);
        });

        // The plain token only lives here and in the notifier; the database keeps its hash (D15).
        String token = invitationTokenGenerator.newToken();
        InvitationTokenHash tokenHash = invitationTokenGenerator.hash(token);
        AdminInvitation invitation = adminInvitationRepository.save(
                AdminInvitation.issue(email, tokenHash, requester.getId(), clockPort.now(), ttl));

        // Notified after saving: never send a token that is not stored.
        invitationNotifier.adminInvited(email, token, invitation.getExpiresAt());
        return invitation;
    }
}
