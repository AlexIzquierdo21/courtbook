package com.alexizquierdo.courtbook.reservation.infrastructure.rest;

import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.exception.InvalidSlotException;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetReservationQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ListUserReservationsQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ReservationFilter;
import com.alexizquierdo.courtbook.reservation.domain.exception.BookingTooFarInAdvanceException;
import com.alexizquierdo.courtbook.reservation.domain.exception.CancellationNotAllowedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.CourtInactiveException;
import com.alexizquierdo.courtbook.reservation.domain.exception.MaxActiveReservationsException;
import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationNotFoundException;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotAlreadyBookedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotInPastException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.shared.domain.DomainException;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.exception.UserNotFoundException;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(ReservationController.class)
class ReservationControllerTest {

    private static final String URI = "/api/v1/reservations";
    private static final UserId PLAYER = UserId.generate();
    private static final CourtId COURT = CourtId.generate();
    private static final ReservationId ID = ReservationId.generate();
    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 20, 18, 30);
    // The reservation of doc 04, and the same one cancelled late
    private static final Reservation CONFIRMED = reservation(ReservationStatus.CONFIRMED, "0.00", null);
    private static final Reservation CANCELLED = reservation(ReservationStatus.CANCELLED, "14.00", START.minusHours(9));
    private static final String REQUEST_JSON = """
            { "courtId": "%s", "start": "2026-11-20T18:30:00" }
            """.formatted(COURT);
    private static final String CONFIRMED_JSON = """
            { "id": "%s", "courtId": "%s", "userId": "%s",
              "start": "2026-11-20T18:30:00", "end": "2026-11-20T20:00:00",
              "price": "28.00", "status": "CONFIRMED", "penalty": "0.00",
              "createdAt": "2026-11-18T09:12:03.123", "cancelledAt": null }
            """.formatted(ID, COURT, PLAYER);
    private static final String CANCELLED_JSON = CONFIRMED_JSON.replace("CONFIRMED", "CANCELLED")
            .replace("\"penalty\": \"0.00\"", "\"penalty\": \"14.00\"")
            .replace("\"cancelledAt\": null", "\"cancelledAt\": \"2026-11-20T09:30:00\"");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CreateReservationUseCase createReservationUseCase;

    @MockitoBean
    private CancelReservationUseCase cancelReservationUseCase;

    @MockitoBean
    private GetReservationQuery getReservationQuery;

    @MockitoBean
    private ListUserReservationsQuery listUserReservationsQuery;

    private static Reservation reservation(ReservationStatus status, String penalty, LocalDateTime cancelledAt) {
        return Reservation.restore(ID, COURT, PLAYER, new TimeSlot(START, START.plusMinutes(90)),
                Money.euros(new BigDecimal("28.00")), status, Money.euros(new BigDecimal(penalty)),
                LocalDateTime.of(2026, 11, 18, 9, 12, 3, 123_000_000), cancelledAt, 0L);
    }

    private MvcTestResult post(String json) {
        return mvc.post().uri(URI).header("X-User-Id", PLAYER.toString())
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult postCancel() {
        return mvc.post().uri(URI + "/" + ID + "/cancel").header("X-User-Id", PLAYER.toString()).exchange();
    }

    private MvcTestResult get(String uri) {
        return mvc.get().uri(uri).header("X-User-Id", PLAYER.toString()).exchange();
    }

    @Test
    void createReturns201WithTheReservationAndItsLocation() {
        when(createReservationUseCase.createReservation(new CreateReservationCommand(PLAYER, COURT, START)))
                .thenReturn(CONFIRMED);

        MvcTestResult result = post(REQUEST_JSON);

        assertThat(result).hasStatus(HttpStatus.CREATED).hasHeader("Location", URI + "/" + ID);
        assertThat(result).bodyJson().isStrictlyEqualTo(CONFIRMED_JSON);
    }

    // Once it is saved, the client has to know: a 406 would hide it
    @ParameterizedTest
    @ValueSource(strings = {"application/xml", "garbage", "application/json;charset=utf-16"})
    void createAnswersJsonWhateverTheClientAccepts(String accept) {
        when(createReservationUseCase.createReservation(any())).thenReturn(CONFIRMED);

        assertThat(mvc.post().uri(URI).header("X-User-Id", PLAYER.toString()).header("Accept", accept)
                .contentType(MediaType.APPLICATION_JSON).content(REQUEST_JSON))
                .hasStatus(HttpStatus.CREATED).hasContentType(MediaType.APPLICATION_JSON);
    }

    @Test
    void createReturns400WithEveryMissingField() {
        MvcTestResult result = post("{}");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_ERROR");
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray()
                .containsExactlyInAnyOrder("courtId", "start");
        verifyNoInteractions(createReservationUseCase);
    }

    // Times have no zone (doc 04). The first one is what JavaScript sends: read as Madrid time it is another slot.
    @ParameterizedTest
    @ValueSource(strings = {"2026-11-20T18:30:00.000Z", "2026-11-20T18:30:00+01:00", "2026-11-20",
            "2026-02-30T18:30:00"})
    void createReturns400WhenTheStartIsNotALocalDateTime(String start) {
        MvcTestResult result = post(REQUEST_JSON.replace("2026-11-20T18:30:00", start));

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        verifyNoInteractions(createReservationUseCase);
    }

    static Stream<Arguments> createErrors() {
        return Stream.of(
                Arguments.of(new UserNotFoundException(PLAYER), HttpStatus.NOT_FOUND),
                Arguments.of(new CourtNotFoundException(COURT), HttpStatus.NOT_FOUND),
                Arguments.of(new SlotAlreadyBookedException(COURT, START), HttpStatus.CONFLICT),
                Arguments.of(new ConcurrentModificationException(), HttpStatus.CONFLICT),
                Arguments.of(new InvalidSlotException("No slot"), HttpStatus.UNPROCESSABLE_CONTENT),
                Arguments.of(new SlotInPastException(), HttpStatus.UNPROCESSABLE_CONTENT),
                Arguments.of(new BookingTooFarInAdvanceException(14), HttpStatus.UNPROCESSABLE_CONTENT),
                Arguments.of(new CourtInactiveException(COURT), HttpStatus.UNPROCESSABLE_CONTENT),
                Arguments.of(new MaxActiveReservationsException(3), HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @ParameterizedTest
    @MethodSource("createErrors")
    void createMapsDomainErrorsToTheContractStatus(DomainException error, HttpStatus status) {
        when(createReservationUseCase.createReservation(any())).thenThrow(error);

        MvcTestResult result = post(REQUEST_JSON);

        assertThat(result).hasStatus(status);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(error.code());
    }

    // The example of "Formato de error" in doc 04
    @Test
    void anErrorHasEveryFieldOfTheContract() {
        when(createReservationUseCase.createReservation(any()))
                .thenThrow(new SlotAlreadyBookedException(COURT, START));

        MvcTestResult result = post(REQUEST_JSON);

        assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "type": "https://courtbook.dev/errors/slot-already-booked", "title": "Slot already booked",
                  "status": 409, "detail": "Court %s is already booked at 2026-11-20T18:30",
                  "instance": "/api/v1/reservations", "code": "SLOT_ALREADY_BOOKED" }
                """.formatted(COURT));
    }

    @Test
    void getByIdReturns200WithTheReservation() {
        when(getReservationQuery.getReservationById(PLAYER, ID)).thenReturn(CONFIRMED);

        MvcTestResult result = get(URI + "/" + ID);

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo(CONFIRMED_JSON);
    }

    @Test
    void getByIdReturns404WhenItDoesNotExistOrIsNotYours() {
        when(getReservationQuery.getReservationById(PLAYER, ID)).thenThrow(new ReservationNotFoundException(ID));

        MvcTestResult result = get(URI + "/" + ID);

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("RESERVATION_NOT_FOUND");
    }

    @ParameterizedTest
    @CsvSource({"'', ACTIVE", "?status=ACTIVE, ACTIVE", "?status=ALL, ALL"})
    void listReturnsTheReservationsOfTheFilterAndTheActiveOnesByDefault(String query, ReservationFilter filter) {
        when(listUserReservationsQuery.listUserReservations(PLAYER, filter)).thenReturn(List.of(CANCELLED, CONFIRMED));

        MvcTestResult result = get(URI + query);

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("[" + CANCELLED_JSON + "," + CONFIRMED_JSON + "]");
    }

    @Test
    void listReturns404WhenTheUserDoesNotExist() {
        when(listUserReservationsQuery.listUserReservations(any(), any())).thenThrow(new UserNotFoundException(PLAYER));

        MvcTestResult result = get(URI);

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("USER_NOT_FOUND");
    }

    @Test
    void listReturns400ForAnUnknownFilter() {
        MvcTestResult result = get(URI + "?status=CANCELLED");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        verifyNoInteractions(listUserReservationsQuery);
    }

    @Test
    void cancelReturns200WithThePenalty() {
        when(cancelReservationUseCase.cancelReservation(new CancelReservationCommand(PLAYER, ID)))
                .thenReturn(CANCELLED);

        MvcTestResult result = postCancel();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo(CANCELLED_JSON);
    }

    static Stream<Arguments> cancelErrors() {
        return Stream.of(
                Arguments.of(new ReservationNotFoundException(ID), HttpStatus.NOT_FOUND),
                Arguments.of(new ConcurrentModificationException(), HttpStatus.CONFLICT),
                Arguments.of(new CancellationNotAllowedException(), HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @ParameterizedTest
    @MethodSource("cancelErrors")
    void cancelMapsDomainErrorsToTheContractStatus(DomainException error, HttpStatus status) {
        when(cancelReservationUseCase.cancelReservation(any())).thenThrow(error);

        MvcTestResult result = postCancel();

        assertThat(result).hasStatus(status);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(error.code());
    }

    @Test
    void everyEndpointReturns400WithoutTheUserIdHeader() {
        assertThat(mvc.post().uri(URI).contentType(MediaType.APPLICATION_JSON).content(REQUEST_JSON))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri(URI)).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri(URI + "/" + ID)).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri(URI + "/" + ID + "/cancel")).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(createReservationUseCase, listUserReservationsQuery, getReservationQuery,
                cancelReservationUseCase);
    }
}
