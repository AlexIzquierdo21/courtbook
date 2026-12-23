package com.alexizquierdo.courtbook.shared.infrastructure.rest;

import com.alexizquierdo.courtbook.shared.domain.DomainException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

// Doc 04, "Mapeo de excepciones a HTTP": one row per domain code (VALIDATION_ERROR is tested in UserControllerTest).
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @ParameterizedTest
    @CsvSource({
            "INVALID_EMAIL, 400",
            "INVALID_PASSWORD, 400",
            "INVALID_USER, 400",
            "INVALID_CLUB, 400",
            "INVALID_MONEY, 400",
            "INVALID_RESERVATION, 400",
            "USER_NOT_FOUND, 404",
            "INVITATION_NOT_FOUND, 404",
            "CLUB_NOT_FOUND, 404",
            "COURT_NOT_FOUND, 404",
            "RESERVATION_NOT_FOUND, 404",
            "ADMIN_REQUIRED, 403",
            "EMAIL_ALREADY_REGISTERED, 409",
            "CLUB_NAME_ALREADY_EXISTS, 409",
            "COURT_NAME_ALREADY_EXISTS, 409",
            "SLOT_ALREADY_BOOKED, 409",
            "CONCURRENT_MODIFICATION, 409",
            "INVALID_SLOT, 422",
            "SLOT_IN_PAST, 422",
            "BOOKING_TOO_FAR_IN_ADVANCE, 422",
            "COURT_INACTIVE, 422",
            "MAX_ACTIVE_RESERVATIONS, 422",
            "CANCELLATION_NOT_ALLOWED, 422",
            "INVITATION_EXPIRED, 422",
            "INVITATION_NOT_PENDING, 422"
    })
    void mapsEachDomainCodeToItsStatus(String code, int status) {
        ProblemDetail problem = handler.handleDomain(new DomainException(code, "detail") {
        });

        assertThat(problem.getStatus()).isEqualTo(status);
        assertThat(problem.getProperties()).containsEntry("code", code);
    }
}
