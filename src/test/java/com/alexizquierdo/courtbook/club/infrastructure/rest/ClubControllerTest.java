package com.alexizquierdo.courtbook.club.infrastructure.rest;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubCommand;
import com.alexizquierdo.courtbook.club.application.port.in.CreateClubUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.in.ListClubsQuery;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNameAlreadyExistsException;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(ClubController.class)
class ClubControllerTest {

    private static final UUID REQUESTER = UUID.randomUUID();
    private static final OpeningHours HOURS = new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0));
    private static final PeakWindow WEEKEND = new PeakWindow(
            Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), LocalTime.of(9, 0), LocalTime.of(14, 0));
    private static final Club CLUB = Club.create("Pádel Norte", "C/ Mayor 1", HOURS, List.of(WEEKEND));

    private static final String REQUEST_JSON = """
            { "name": "Pádel Norte", "address": "C/ Mayor 1", "opensAt": "08:00", "closesAt": "23:00",
              "peakWindows": [ { "days": ["SATURDAY", "SUNDAY"], "from": "09:00", "to": "14:00" } ] }
            """;
    private static final String RESPONSE_JSON = """
            { "id": "%s", "name": "Pádel Norte", "address": "C/ Mayor 1", "opensAt": "08:00", "closesAt": "23:00",
              "peakWindows": [ { "days": ["SATURDAY", "SUNDAY"], "from": "09:00", "to": "14:00" } ] }
            """.formatted(CLUB.getId().value());

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CreateClubUseCase createClubUseCase;

    @MockitoBean
    private GetClubQuery getClubQuery;

    @MockitoBean
    private ListClubsQuery listClubsQuery;

    private MvcTestResult post(String json) {
        return mvc.post().uri("/api/v1/clubs").header("X-User-Id", REQUESTER.toString())
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    @Test
    void createReturns201WithLocationAndTheClub() {
        when(createClubUseCase.createClub(any())).thenReturn(CLUB);

        MvcTestResult result = post(REQUEST_JSON);

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "/api/v1/clubs/" + CLUB.getId().value());
        assertThat(result).bodyJson().isStrictlyEqualTo(RESPONSE_JSON);
        verify(createClubUseCase).createClub(new CreateClubCommand(
                UserId.of(REQUESTER), "Pádel Norte", "C/ Mayor 1", HOURS, List.of(WEEKEND)));
    }

    @Test
    void createReturns400WithEveryMissingField() {
        MvcTestResult result = post("""
                { "name": " ", "peakWindows": [ { "days": [], "from": "09:00" } ] }
                """);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_ERROR");
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactlyInAnyOrder(
                "name", "address", "opensAt", "closesAt", "peakWindows[0].days", "peakWindows[0].to");
        verifyNoInteractions(createClubUseCase);
    }

    // Each case breaks one part of a valid request.
    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', quoteCharacter = '#', value = {
            "closes before opening      | \"23:00\"                | \"07:00\"   | INVALID_CLUB",
            "window ends before it starts | \"14:00\"              | \"08:30\"   | INVALID_CLUB",
            "null window                | { \"days\": [\"SATURDAY\", \"SUNDAY\"], \"from\": \"09:00\", \"to\": \"14:00\" } | null | VALIDATION_ERROR",
            "null day                   | \"SUNDAY\"               | null        | BAD_REQUEST",
            "unknown day                | \"SUNDAY\"               | \"DOMINGO\" | BAD_REQUEST",
            "day as a number            | \"SUNDAY\"               | 1           | BAD_REQUEST",
            "time with seconds          | \"08:00\"                | \"08:00:30\" | BAD_REQUEST"
    })
    void createReturns400ForInvalidValues(String scenario, String valid, String invalid, String code) {
        MvcTestResult result = post(REQUEST_JSON.replace(valid, invalid));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(code);
        verifyNoInteractions(createClubUseCase);
    }

    @Test
    void createReturns400WithoutTheUserIdHeader() {
        MvcTestResult result = mvc.post().uri("/api/v1/clubs")
                .contentType(MediaType.APPLICATION_JSON).content(REQUEST_JSON).exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(createClubUseCase);
    }

    @Test
    void createReturns403WhenTheRequesterIsNotAnAdmin() {
        when(createClubUseCase.createClub(any())).thenThrow(new AdminRequiredException());

        MvcTestResult result = post(REQUEST_JSON);

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("ADMIN_REQUIRED");
    }

    @Test
    void createReturns409WhenTheNameIsTaken() {
        when(createClubUseCase.createClub(any())).thenThrow(new ClubNameAlreadyExistsException());

        MvcTestResult result = post(REQUEST_JSON);

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("CLUB_NAME_ALREADY_EXISTS");
    }

    @Test
    void listReturnsEveryClub() {
        when(listClubsQuery.listClubs()).thenReturn(List.of(CLUB));

        MvcTestResult result = mvc.get().uri("/api/v1/clubs").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("[" + RESPONSE_JSON + "]");
    }

    @Test
    void getReturnsTheClub() {
        when(getClubQuery.getClubById(CLUB.getId())).thenReturn(CLUB);

        MvcTestResult result = mvc.get().uri("/api/v1/clubs/{id}", CLUB.getId().value()).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo(RESPONSE_JSON);
    }

    @Test
    void getReturns404WhenTheClubDoesNotExist() {
        ClubId unknown = ClubId.generate();
        when(getClubQuery.getClubById(unknown)).thenThrow(new ClubNotFoundException(unknown));

        MvcTestResult result = mvc.get().uri("/api/v1/clubs/{id}", unknown.value()).exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("CLUB_NOT_FOUND");
    }
}
