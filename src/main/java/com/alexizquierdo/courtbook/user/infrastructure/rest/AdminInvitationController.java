package com.alexizquierdo.courtbook.user.infrastructure.rest;

import com.alexizquierdo.courtbook.shared.infrastructure.rest.UserIdHeader;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptAdminInvitationUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminUseCase;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.AcceptInvitationRequest;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.AdminInvitationResponse;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.InviteAdminRequest;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.UserResponse;
import com.alexizquierdo.courtbook.user.infrastructure.rest.mapper.AdminInvitationRestMapper;
import com.alexizquierdo.courtbook.user.infrastructure.rest.mapper.UserRestMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping(AdminInvitationController.BASE_PATH)
public class AdminInvitationController {

    static final String BASE_PATH = "/api/v1/admin/invitations";

    private final InviteAdminUseCase inviteAdminUseCase;
    private final AcceptAdminInvitationUseCase acceptAdminInvitationUseCase;

    public AdminInvitationController(InviteAdminUseCase inviteAdminUseCase,
                                     AcceptAdminInvitationUseCase acceptAdminInvitationUseCase) {
        this.inviteAdminUseCase = inviteAdminUseCase;
        this.acceptAdminInvitationUseCase = acceptAdminInvitationUseCase;
    }

    // Admin endpoint: the use case checks the role of X-User-Id (ADMIN_REQUIRED).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminInvitationResponse invite(@RequestHeader(UserIdHeader.NAME) UUID requesterId,
                                          @Valid @RequestBody InviteAdminRequest request) {
        return AdminInvitationRestMapper.toResponse(
                inviteAdminUseCase.inviteAdmin(AdminInvitationRestMapper.toCommand(requesterId, request)));
    }

    // Public endpoint: the token is the credential.
    @PostMapping("/accept")
    public ResponseEntity<UserResponse> accept(@Valid @RequestBody AcceptInvitationRequest request) {
        User admin = acceptAdminInvitationUseCase.acceptInvitation(AdminInvitationRestMapper.toCommand(request));
        return ResponseEntity.created(URI.create(UserController.BASE_PATH + "/" + admin.getId().value()))
                .body(UserRestMapper.toResponse(admin));
    }
}
