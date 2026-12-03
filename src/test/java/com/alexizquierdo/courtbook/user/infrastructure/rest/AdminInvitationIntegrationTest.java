package com.alexizquierdo.courtbook.user.infrastructure.rest;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.user.application.port.out.AdminInvitationRepository;
import com.alexizquierdo.courtbook.user.application.port.out.InvitationNotifier;
import com.alexizquierdo.courtbook.user.application.port.out.UserRepository;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import com.alexizquierdo.courtbook.user.infrastructure.security.SecureRandomTokenGenerator;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

// Session 7: bootstrap ADMIN -> invite -> token from the spy notifier -> accept, against MySQL.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminInvitationIntegrationTest {

    private static final String ROOT_EMAIL = "root@courtbook.dev";
    // Generated, not hardcoded: no password literal for secret scanners (GitGuardian) to flag.
    // "Aa1!" satisfies PlainPassword's character rules; the UUID adds length.
    private static final String PASSWORD = "Aa1!" + UUID.randomUUID();

    @DynamicPropertySource
    static void adminProperties(DynamicPropertyRegistry registry) {
        registry.add("courtbook.bootstrap.admin.email", () -> ROOT_EMAIL);
        registry.add("courtbook.bootstrap.admin.password", () -> PASSWORD);
    }

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoSpyBean
    private InvitationNotifier notifier;

    @MockitoSpyBean
    private AdminInvitationRepository invitations;

    // Each test invites its own email: the database is shared by every test in this class.
    private static String newEmail() {
        return "new.admin." + UUID.randomUUID() + "@x.com";
    }

    private UserId rootId() {
        return userRepository.findByEmail(Email.of(ROOT_EMAIL)).orElseThrow().getId();
    }

    private MvcTestResult invite(UUID requesterId, String email) {
        return mvc.post().uri("/api/v1/admin/invitations").header("X-User-Id", requesterId.toString())
                .contentType(MediaType.APPLICATION_JSON).content("{ \"email\": \"%s\" }".formatted(email)).exchange();
    }

    private MvcTestResult accept(String token) {
        return mvc.post().uri("/api/v1/admin/invitations/accept").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "token": "%s", "firstName": "Eva", "lastName": "Martín", "password": "%s" }
                        """.formatted(token, PASSWORD))
                .exchange();
    }

    // The invited person only gets the token through the notifier.
    private String tokenSentTo(String email) {
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(notifier).adminInvited(eq(Email.of(email)), token.capture(), any());
        return token.getValue();
    }

    private static String json(MvcTestResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    @Test
    void theBootstrapAdminInvitesAndTheInvitedPersonBecomesAdmin() throws Exception {
        String email = newEmail();

        MvcTestResult invited = invite(rootId().value(), email);
        assertThat(invited).hasStatus(HttpStatus.CREATED);
        assertThat(invited).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
        String token = tokenSentTo(email);
        assertThat(invited).bodyText().doesNotContain(token);

        MvcTestResult accepted = accept(token);

        assertThat(accepted).hasStatus(HttpStatus.CREATED);
        assertThat(accepted).bodyJson().extractingPath("$.email").isEqualTo(email);
        assertThat(accepted).bodyJson().extractingPath("$.role").isEqualTo("ADMIN");
        String adminId = json(accepted, "$.id");
        assertThat(userRepository.findById(UserId.of(UUID.fromString(adminId)))).get()
                .satisfies(admin -> assertThat(admin.isAdmin()).isTrue());
        assertThat(jdbc.queryForObject("SELECT status FROM admin_invitation WHERE email = ?", String.class, email))
                .isEqualTo("ACCEPTED");
    }

    @Test
    void theTableNeverHoldsThePlainToken() {
        String email = newEmail();
        invite(rootId().value(), email);
        String token = tokenSentTo(email);

        assertThat(jdbc.queryForObject("SELECT token_hash FROM admin_invitation WHERE email = ?", String.class, email))
                .isEqualTo(new SecureRandomTokenGenerator().hash(token).value());
        accept(token);

        List<String> cells = jdbc.queryForList("SELECT * FROM admin_invitation").stream()
                .flatMap(row -> row.values().stream())
                .map(String::valueOf)
                .toList();
        assertThat(cells).noneMatch(cell -> cell.contains(token));
    }

    @Test
    void aPlayerGets403AdminRequired() throws Exception {
        MvcTestResult registered = mvc.post().uri("/api/v1/users").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "firstName": "Ana", "lastName": "López", "email": "%s", "password": "%s" }
                        """.formatted(newEmail(), PASSWORD))
                .exchange();
        UUID playerId = UUID.fromString(json(registered, "$.id"));
        String email = newEmail();

        MvcTestResult result = invite(playerId, email);

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("ADMIN_REQUIRED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM admin_invitation WHERE email = ?", Integer.class, email))
                .isZero();
    }

    // Both requests read the PENDING invitation before either writes, so the race always happens:
    // the @Version update lets one through and the other gets 409 CONCURRENT_MODIFICATION (doc 03).
    @Test
    void twoSimultaneousAcceptancesGiveOne201AndOne409() throws Exception {
        String email = newEmail();
        invite(rootId().value(), email);
        String token = tokenSentTo(email);

        CyclicBarrier bothRead = new CyclicBarrier(2);
        doAnswer(call -> {
            Object invitation = call.callRealMethod();
            bothRead.await(10, TimeUnit.SECONDS);
            return invitation;
        }).when(invitations).findByTokenHash(any());

        Callable<MvcTestResult> acceptance = () -> accept(token);
        List<MvcTestResult> results;
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<MvcTestResult>> futures = pool.invokeAll(List.of(acceptance, acceptance), 30, TimeUnit.SECONDS);
            results = List.of(futures.get(0).get(), futures.get(1).get());
        }

        assertThat(results).extracting(r -> r.getResponse().getStatus())
                .containsExactlyInAnyOrder(201, 409);
        MvcTestResult loser = results.stream().filter(r -> r.getResponse().getStatus() == 409).findFirst().orElseThrow();
        assertThat(loser).bodyJson().extractingPath("$.code").isEqualTo("CONCURRENT_MODIFICATION");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE email = ?", Integer.class, email))
                .isEqualTo(1);
    }
}
