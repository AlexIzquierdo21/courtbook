package com.alexizquierdo.courtbook.user.infrastructure.rest;

import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptAdminInvitationUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptInvitationCommand;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminCommand;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminUseCase;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationExpiredException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.AcceptInvitationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(AdminInvitationController.class)
class AdminInvitationControllerTest {

    // Generated, not hardcoded: no password or token literal for secret scanners (GitGuardian) to flag.
    // "Aa1!" satisfies PlainPassword's character rules; the UUID adds length.
    private static final String PASSWORD = "Aa1!" + UUID.randomUUID();
    private static final String TOKEN = UUID.randomUUID().toString();
    private static final UUID REQUESTER = UUID.randomUUID();
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 10, 0);
    private static final AdminInvitation INVITATION = AdminInvitation.issue(Email.of("new.admin@x.com"),
            new InvitationTokenHash("a".repeat(64)), UserId.of(REQUESTER), NOW, Duration.ofHours(72));
    private static final User NEW_ADMIN = User.createAdmin("Eva", "Martín", Email.of("new.admin@x.com"),
            new PasswordHash("$2a$10$abcdefghijklmnopqrstuv"));

    private static final String ACCEPT_JSON = """
            { "token": "%s", "firstName": "Eva", "lastName": "Martín", "password": "%s" }
            """.formatted(TOKEN, PASSWORD);

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private InviteAdminUseCase inviteAdminUseCase;

    @MockitoBean
    private AcceptAdminInvitationUseCase acceptAdminInvitationUseCase;

    private MvcTestResult postInvite(String json) {
        return mvc.post().uri("/api/v1/admin/invitations").header("X-User-Id", REQUESTER.toString())
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult postAccept(String json) {
        return mvc.post().uri("/api/v1/admin/invitations/accept")
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    @Test
    void inviteReturns201WithTheInvitationAndNoToken() {
        when(inviteAdminUseCase.inviteAdmin(any())).thenReturn(INVITATION);

        MvcTestResult result = postInvite("""
                { "email": "new.admin@x.com" }
                """);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "id": "%s", "email": "new.admin@x.com", "status": "PENDING", "expiresAt": "2026-12-06T10:00:00" }
                """.formatted(INVITATION.getId().value()));
        verify(inviteAdminUseCase).inviteAdmin(new InviteAdminCommand(UserId.of(REQUESTER), "new.admin@x.com"));
    }

    @Test
    void inviteReturns400WithoutTheUserIdHeader() {
        MvcTestResult result = mvc.post().uri("/api/v1/admin/invitations")
                .contentType(MediaType.APPLICATION_JSON).content("{ \"email\": \"new.admin@x.com\" }").exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(inviteAdminUseCase);
    }

    @Test
    void inviteReturns400WhenTheEmailIsMissing() {
        MvcTestResult result = postInvite("{}");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_ERROR");
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactly("email");
        verifyNoInteractions(inviteAdminUseCase);
    }

    @Test
    void inviteReturns403WhenTheRequesterIsNotAnAdmin() {
        when(inviteAdminUseCase.inviteAdmin(any())).thenThrow(new AdminRequiredException());

        MvcTestResult result = postInvite("{ \"email\": \"new.admin@x.com\" }");

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("ADMIN_REQUIRED");
    }

    @Test
    void acceptReturns201WithLocationAndTheAdminWithoutPassword() {
        when(acceptAdminInvitationUseCase.acceptInvitation(any())).thenReturn(NEW_ADMIN);

        MvcTestResult result = postAccept(ACCEPT_JSON);

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "/api/v1/users/" + NEW_ADMIN.getId().value());
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "id": "%s", "firstName": "Eva", "lastName": "Martín", "email": "new.admin@x.com", "role": "ADMIN" }
                """.formatted(NEW_ADMIN.getId().value()));
        assertThat(result).bodyText().doesNotContainIgnoringCase("password").doesNotContain(PASSWORD);
        verify(acceptAdminInvitationUseCase).acceptInvitation(
                new AcceptInvitationCommand(TOKEN, "Eva", "Martín", PASSWORD));
    }

    @Test
    void acceptReturns400WithErrorsAndNeverEchoesTheSecrets() {
        MvcTestResult result = postAccept("""
                { "token": " ", "firstName": "Eva", "lastName": "", "password": "%s" }
                """.formatted(PASSWORD));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray()
                .containsExactlyInAnyOrder("token", "lastName");
        assertThat(result).bodyText().doesNotContain(PASSWORD);
        verifyNoInteractions(acceptAdminInvitationUseCase);
    }

    @Test
    void acceptMapsInvitationErrorsToTheContractStatus() {
        when(acceptAdminInvitationUseCase.acceptInvitation(any()))
                .thenThrow(new InvitationExpiredException())
                .thenThrow(new ConcurrentModificationException());

        MvcTestResult expired = postAccept(ACCEPT_JSON);
        MvcTestResult raced = postAccept(ACCEPT_JSON);

        assertThat(expired).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(expired).bodyJson().extractingPath("$.code").isEqualTo("INVITATION_EXPIRED");
        assertThat(raced).hasStatus(HttpStatus.CONFLICT);
        assertThat(raced).bodyJson().extractingPath("$.code").isEqualTo("CONCURRENT_MODIFICATION");
    }

    @Test
    void requestToStringHidesTheTokenAndThePassword() {
        String text = new AcceptInvitationRequest(
                TOKEN, "Eva", "Martín", PASSWORD).toString();

        assertThat(text).doesNotContain(TOKEN).doesNotContain(PASSWORD);
    }
}
