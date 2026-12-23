package com.alexizquierdo.courtbook.reservation.infrastructure.rest;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.application.port.out.UserRepository;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

// Session 14: the real use cases and limits of application.yaml over HTTP, against MySQL. Only the clock is fixed.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReservationIntegrationTest {

    // The dates of doc 04: on Wednesday, a slot of Friday at peak time
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 18, 9, 12, 3, 123_000_000);
    private static final String START = "2026-11-20T18:30:00";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private ClubRepository clubs;

    @Autowired
    private CourtRepository courts;

    @MockitoBean
    private ClockPort clock;

    private UserId player;
    private CourtId court;

    // Each test has its own player and court: the database is shared by every test in this class.
    @BeforeEach
    void aPlayerAndACourt() {
        when(clock.now()).thenReturn(NOW);
        player = newPlayer();
        Club club = clubs.save(Club.create("Club " + UUID.randomUUID(), "C/ Mayor 1",
                new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0)),
                List.of(new PeakWindow(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                        LocalTime.of(18, 0), LocalTime.of(22, 0)))));
        court = courts.save(Court.create(club.getId(), "Pista 1", Sport.PADEL, Duration.ofMinutes(90),
                new CourtPricing(Money.euros(new BigDecimal("18.00")), Money.euros(new BigDecimal("28.00"))))).getId();
    }

    private UserId newPlayer() {
        return users.save(User.create("Ana", "López", Email.of(UUID.randomUUID() + "@x.com"),
                new PasswordHash("not a real hash"))).getId();
    }

    private MvcTestResult book(UserId user, String start) {
        return mvc.post().uri("/api/v1/reservations").header("X-User-Id", user.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"courtId\": \"%s\", \"start\": \"%s\" }".formatted(court, start)).exchange();
    }

    private MvcTestResult get(String uri) {
        return mvc.get().uri("/api/v1" + uri).header("X-User-Id", player.toString()).exchange();
    }

    private List<Boolean> available(String date) throws Exception {
        return JsonPath.read(body(get("/courts/" + court + "/availability?date=" + date)), "$.slots[*].available");
    }

    private static String body(MvcTestResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    private static String id(MvcTestResult result) throws Exception {
        return JsonPath.read(body(result), "$.id");
    }

    @Test
    void aBookingIsTheSameInEveryEndpointAndTakesTheSlot() throws Exception {
        MvcTestResult booked = book(player, START);

        assertThat(booked).hasStatus(HttpStatus.CREATED);
        assertThat(booked).bodyJson().extractingPath("$.price").isEqualTo("28.00");
        assertThat(booked).bodyJson().extractingPath("$.createdAt").isEqualTo("2026-11-18T09:12:03.123");
        assertThat(get("/reservations/" + id(booked))).bodyJson().isStrictlyEqualTo(body(booked));
        assertThat(get("/reservations")).bodyJson().isStrictlyEqualTo("[" + body(booked) + "]");
        // 18:30 is the eighth of the ten slots
        assertThat(available("2026-11-20"))
                .containsExactly(true, true, true, true, true, true, true, false, true, true);

        MvcTestResult repeated = book(newPlayer(), START);
        assertThat(repeated).hasStatus(HttpStatus.CONFLICT);
        assertThat(repeated).bodyJson().extractingPath("$.code").isEqualTo("SLOT_ALREADY_BOOKED");
    }

    // D6: exactly 24 hours before it is still free, and one minute later it costs half the price
    @ParameterizedTest
    @CsvSource({"2026-11-19T18:30:00, 0.00", "2026-11-19T18:31:00, 14.00"})
    void cancellingFreesTheSlotAndMayHaveAPenalty(String now, String penalty) throws Exception {
        String id = id(book(player, START));
        when(clock.now()).thenReturn(LocalDateTime.parse(now));

        MvcTestResult cancelled = mvc.post().uri("/api/v1/reservations/" + id + "/cancel")
                .header("X-User-Id", player.toString()).exchange();

        assertThat(cancelled).hasStatusOk();
        assertThat(cancelled).bodyJson().extractingPath("$.status").isEqualTo("CANCELLED");
        assertThat(cancelled).bodyJson().extractingPath("$.penalty").isEqualTo(penalty);
        assertThat(cancelled).bodyJson().extractingPath("$.cancelledAt").isEqualTo(now);
        assertThat(get("/reservations")).bodyJson().isStrictlyEqualTo("[]");
        assertThat(get("/reservations?status=ALL")).bodyJson().isStrictlyEqualTo("[" + body(cancelled) + "]");
        assertThat(book(newPlayer(), START)).hasStatus(HttpStatus.CREATED);
    }

    // D4 and D5: at most 3 active reservations, and up to 14 days in advance
    @Test
    void theLimitsAreThoseOfApplicationYaml() {
        for (String start : List.of("2026-11-20T08:00:00", "2026-11-20T09:30:00", "2026-12-02T21:30:00")) {
            assertThat(book(player, start)).hasStatus(HttpStatus.CREATED);
        }
        MvcTestResult fourth = book(player, START);
        assertThat(fourth).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(fourth).bodyJson().extractingPath("$.code").isEqualTo("MAX_ACTIVE_RESERVATIONS");

        MvcTestResult tooFar = book(newPlayer(), "2026-12-03T08:00:00");
        assertThat(tooFar).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(tooFar).bodyJson().extractingPath("$.code").isEqualTo("BOOKING_TOO_FAR_IN_ADVANCE");
    }

    // MySQL has no negative years: asking it for one was a 500
    @ParameterizedTest
    @ValueSource(strings = {"2026-11-17", "-0001-01-01", "-999999999-01-01"})
    void aPastDayHasNothingFree(String date) throws Exception {
        assertThat(available(date)).hasSize(10).containsOnly(false);
    }
}
