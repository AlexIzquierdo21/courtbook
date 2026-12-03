package com.alexizquierdo.courtbook.user.application.usecase;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptAdminInvitationUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptInvitationCommand;
import com.alexizquierdo.courtbook.user.application.port.out.AdminInvitationRepository;
import com.alexizquierdo.courtbook.user.application.port.out.InvitationTokenGenerator;
import com.alexizquierdo.courtbook.user.application.port.out.PasswordHasher;
import com.alexizquierdo.courtbook.user.application.port.out.UserRepository;
import com.alexizquierdo.courtbook.user.domain.exception.EmailAlreadyRegisteredException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationNotFoundException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.PlainPassword;

public class AcceptAdminInvitationService implements AcceptAdminInvitationUseCase {

    private final UserRepository userRepository;
    private final AdminInvitationRepository adminInvitationRepository;
    private final InvitationTokenGenerator invitationTokenGenerator;
    private final PasswordHasher passwordHasher;
    private final ClockPort clockPort;

    public AcceptAdminInvitationService(UserRepository userRepository,
                                        AdminInvitationRepository adminInvitationRepository,
                                        InvitationTokenGenerator invitationTokenGenerator,
                                        PasswordHasher passwordHasher,
                                        ClockPort clockPort) {
        this.userRepository = userRepository;
        this.adminInvitationRepository = adminInvitationRepository;
        this.invitationTokenGenerator = invitationTokenGenerator;
        this.passwordHasher = passwordHasher;
        this.clockPort = clockPort;
    }

    @Override
    public User acceptInvitation(AcceptInvitationCommand command) {
        // Input first, as in RegisterUserService: a bad password must not touch the invitation.
        PlainPassword password = new PlainPassword(command.plainPassword());

        AdminInvitation invitation = adminInvitationRepository
                .findByTokenHash(invitationTokenGenerator.hash(command.token()))
                .orElseThrow(InvitationNotFoundException::new);

        // Expiry and "already used or revoked" are the aggregate's rules (doc 02).
        invitation.accept(clockPort.now());

        // Promoting a PLAYER who registered after the invitation is out of scope (R9).
        if (userRepository.existsByEmail(invitation.getEmail())) {
            throw new EmailAlreadyRegisteredException();
        }

        // The email comes from the invitation, never from the request.
        User admin = User.createAdmin(command.firstName(), command.lastName(),
                invitation.getEmail(), passwordHasher.hash(password));
        // Invitation first: its version check settles a race between two acceptances (CONCURRENT_MODIFICATION,
        // doc 03) before the loser's user insert can clash on the email.
        adminInvitationRepository.save(invitation);
        return userRepository.save(admin);
    }
}
