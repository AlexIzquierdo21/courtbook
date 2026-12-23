package com.alexizquierdo.courtbook.club.infrastructure.rest;

import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.ListCourtsQuery;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNotFoundException;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNameAlreadyExistsException;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.DomainException;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(CourtController.class)
class CourtControllerTest {

    private static final UUID REQUESTER = UUID.randomUUID();
    private static final ClubId CLUB = ClubId.generate();
    private static final Money OFF_PEAK = Money.euros(new BigDecimal("18.00"));
    private static final Money PEAK = Money.euros(new BigDecimal("28.50"));
    private static final Court COURT = court(true);

    private static final String REQUEST_JSON = """
            { "name": "Pista 1", "sport": "PADEL", "slotMinutes": 90, "offPeakPrice": "18.00", "peakPrice": "28.50" }
            """;

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CreateCourtUseCase createCourtUseCase;

    @MockitoBean
    private DeactivateCourtUseCase deactivateCourtUseCase;

    @MockitoBean
    private ListCourtsQuery listCourtsQuery;

    private static Court court(boolean active) {
        return Court.restore(CourtId.generate(), CLUB, "Pista 1", Sport.PADEL, Duration.ofMinutes(90),
                new CourtPricing(OFF_PEAK, PEAK), active);
    }

    private static String responseJson(Court court) {
        return """
                { "id": "%s", "clubId": "%s", "name": "Pista 1", "sport": "PADEL", "slotMinutes": 90,
                  "offPeakPrice": "18.00", "peakPrice": "28.50", "active": %s }
                """.formatted(court.getId().value(), CLUB.value(), court.isActive());
    }

    private MvcTestResult postCourt(String json) {
        return mvc.post().uri("/api/v1/clubs/{clubId}/courts", CLUB.value()).header("X-User-Id", REQUESTER.toString())
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult postDeactivate(CourtId courtId) {
        return mvc.post().uri("/api/v1/courts/{courtId}/deactivate", courtId.value())
                .header("X-User-Id", REQUESTER.toString()).exchange();
    }

    @Test
    void createReturns201WithTheCourt() {
        when(createCourtUseCase.createCourt(any())).thenReturn(COURT);

        MvcTestResult result = postCourt(REQUEST_JSON);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().isStrictlyEqualTo(responseJson(COURT));
        verify(createCourtUseCase).createCourt(new CreateCourtCommand(UserId.of(REQUESTER), CLUB, "Pista 1",
                Sport.PADEL, Duration.ofMinutes(90), OFF_PEAK, PEAK));
    }

    @Test
    void createReturns400WithEveryMissingField() {
        MvcTestResult result = postCourt("{}");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_ERROR");
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray()
                .containsExactlyInAnyOrder("name", "sport", "slotMinutes", "offPeakPrice", "peakPrice");
        verifyNoInteractions(createCourtUseCase);
    }

    // Each case breaks one field of a valid request. The last price would take a gigabyte as a plain number.
    @ParameterizedTest(name = "{1}")
    @CsvSource(delimiter = '|', quoteCharacter = '#', value = {
            "\"PADEL\" | \"SQUASH\"          | BAD_REQUEST",
            "\"PADEL\" | 1                   | BAD_REQUEST",
            "90        | 90.5                | BAD_REQUEST",
            "90        | 0                   | VALIDATION_ERROR",
            "\"18.00\" | \"-0.01\"           | VALIDATION_ERROR",
            "\"18.00\" | \"18.005\"          | VALIDATION_ERROR",
            "\"18.00\" | \"1000000.00\"      | VALIDATION_ERROR",
            "\"18.00\" | \"1E+1000000000\"   | VALIDATION_ERROR",
            "\"18.00\" | \"gratis\"          | BAD_REQUEST"
    })
    void createReturns400ForInvalidValues(String valid, String invalid, String code) {
        MvcTestResult result = postCourt(REQUEST_JSON.replace(valid, invalid));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(code);
        verifyNoInteractions(createCourtUseCase);
    }

    static Stream<Arguments> createErrors() {
        return Stream.of(
                Arguments.of(new AdminRequiredException(), HttpStatus.FORBIDDEN),
                Arguments.of(new ClubNotFoundException(CLUB), HttpStatus.NOT_FOUND),
                Arguments.of(new CourtNameAlreadyExistsException(), HttpStatus.CONFLICT));
    }

    @ParameterizedTest
    @MethodSource("createErrors")
    void createMapsDomainErrorsToTheContractStatus(DomainException error, HttpStatus status) {
        when(createCourtUseCase.createCourt(any())).thenThrow(error);

        MvcTestResult result = postCourt(REQUEST_JSON);

        assertThat(result).hasStatus(status);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(error.code());
    }

    @Test
    void listReturnsTheCourtsOfTheClub() {
        when(listCourtsQuery.listCourts(CLUB)).thenReturn(List.of(COURT));

        MvcTestResult result = mvc.get().uri("/api/v1/clubs/{clubId}/courts", CLUB.value()).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("[" + responseJson(COURT) + "]");
    }

    @Test
    void deactivateReturns200WithTheInactiveCourt() {
        Court inactive = court(false);
        when(deactivateCourtUseCase.deactivateCourt(new DeactivateCourtCommand(UserId.of(REQUESTER), inactive.getId())))
                .thenReturn(inactive);

        MvcTestResult result = postDeactivate(inactive.getId());

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo(responseJson(inactive));
    }

    static Stream<Arguments> deactivateErrors() {
        return Stream.of(
                Arguments.of(new AdminRequiredException(), HttpStatus.FORBIDDEN),
                Arguments.of(new CourtNotFoundException(COURT.getId()), HttpStatus.NOT_FOUND));
    }

    @ParameterizedTest
    @MethodSource("deactivateErrors")
    void deactivateMapsDomainErrorsToTheContractStatus(DomainException error, HttpStatus status) {
        when(deactivateCourtUseCase.deactivateCourt(any())).thenThrow(error);

        MvcTestResult result = postDeactivate(COURT.getId());

        assertThat(result).hasStatus(status);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(error.code());
    }

    @Test
    void adminEndpointsReturn400WithoutTheUserIdHeader() {
        assertThat(mvc.post().uri("/api/v1/clubs/{clubId}/courts", CLUB.value())
                .contentType(MediaType.APPLICATION_JSON).content(REQUEST_JSON).exchange())
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri("/api/v1/courts/{courtId}/deactivate", COURT.getId().value()).exchange())
                .hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(createCourtUseCase, deactivateCourtUseCase);
    }
}
