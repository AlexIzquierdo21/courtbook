package com.alexizquierdo.courtbook.reservation.infrastructure.rest;

import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetAvailabilityQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.SlotAvailability;
import com.alexizquierdo.courtbook.reservation.domain.exception.BookingTooFarInAdvanceException;
import com.alexizquierdo.courtbook.shared.domain.DomainException;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// It is public: no request here sends X-User-Id.
@WebMvcTest(AvailabilityController.class)
class AvailabilityControllerTest {

    private static final CourtId COURT = CourtId.generate();
    private static final LocalDate DATE = LocalDate.of(2026, 11, 20);

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private GetAvailabilityQuery getAvailabilityQuery;

    private static SlotAvailability slot(int hour, int minute, boolean free, String price, boolean peak) {
        return new SlotAvailability(
                new TimeSlot(DATE.atTime(hour, minute), DATE.atTime(hour, minute).plusMinutes(90)),
                free, Money.euros(new BigDecimal(price)), peak);
    }

    private MvcTestResult get(String query) {
        return mvc.get().uri("/api/v1/courts/" + COURT + "/availability" + query).exchange();
    }

    // The example of doc 04
    @Test
    void returnsTheSlotsOfTheDay() {
        when(getAvailabilityQuery.getAvailability(COURT, DATE)).thenReturn(List.of(
                slot(8, 0, true, "18.00", false), slot(18, 30, false, "28.00", true)));

        MvcTestResult result = get("?date=2026-11-20");

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().isStrictlyEqualTo("""
                { "courtId": "%s", "date": "2026-11-20", "slots": [
                  { "start": "2026-11-20T08:00:00", "end": "2026-11-20T09:30:00",
                    "available": true, "peak": false, "price": "18.00" },
                  { "start": "2026-11-20T18:30:00", "end": "2026-11-20T20:00:00",
                    "available": false, "peak": true, "price": "28.00" }] }
                """.formatted(COURT));
    }

    // Without a format of its own, Spring would read 11/20/26 in the language of the client
    @ParameterizedTest
    @ValueSource(strings = {"", "?date=", "?date=11/20/26", "?date=2026-02-30", "?date=2026-11-20Z",
            "?date=2026-11-20T18:30:00"})
    void returns400WhenTheDateIsMissingOrInvalid(String query) {
        MvcTestResult result = get(query);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        verifyNoInteractions(getAvailabilityQuery);
    }

    static Stream<Arguments> errors() {
        return Stream.of(
                Arguments.of(new CourtNotFoundException(COURT), HttpStatus.NOT_FOUND),
                Arguments.of(new BookingTooFarInAdvanceException(14), HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @ParameterizedTest
    @MethodSource("errors")
    void mapsDomainErrorsToTheContractStatus(DomainException error, HttpStatus status) {
        when(getAvailabilityQuery.getAvailability(any(), any())).thenThrow(error);

        MvcTestResult result = get("?date=2026-11-20");

        assertThat(result).hasStatus(status);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo(error.code());
    }
}
