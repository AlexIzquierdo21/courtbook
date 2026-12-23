package com.alexizquierdo.courtbook.reservation.infrastructure.rest;

import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetReservationQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ListUserReservationsQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ReservationFilter;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto.CreateReservationRequest;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto.ReservationResponse;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.mapper.ReservationRestMapper;
import com.alexizquierdo.courtbook.shared.infrastructure.rest.UserIdHeader;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ReservationController.BASE_PATH)
public class ReservationController {

    static final String BASE_PATH = "/api/v1/reservations";

    private final CreateReservationUseCase createReservationUseCase;
    private final CancelReservationUseCase cancelReservationUseCase;
    private final GetReservationQuery getReservationQuery;
    private final ListUserReservationsQuery listUserReservationsQuery;

    public ReservationController(CreateReservationUseCase createReservationUseCase,
                                 CancelReservationUseCase cancelReservationUseCase,
                                 GetReservationQuery getReservationQuery,
                                 ListUserReservationsQuery listUserReservationsQuery) {
        this.createReservationUseCase = createReservationUseCase;
        this.cancelReservationUseCase = cancelReservationUseCase;
        this.getReservationQuery = getReservationQuery;
        this.listUserReservationsQuery = listUserReservationsQuery;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(@RequestHeader(UserIdHeader.NAME) UUID requesterId,
                                                      @Valid @RequestBody CreateReservationRequest request) {
        Reservation reservation = createReservationUseCase.createReservation(
                ReservationRestMapper.toCommand(requesterId, request));
        return ResponseEntity.created(URI.create(BASE_PATH + "/" + reservation.getId().value()))
                .body(ReservationRestMapper.toResponse(reservation));
    }

    // Someone else's reservation is a 404, as if it did not exist: the use case hides it (doc 04).
    @GetMapping("/{id}")
    public ReservationResponse getById(@RequestHeader(UserIdHeader.NAME) UUID requesterId, @PathVariable UUID id) {
        return ReservationRestMapper.toResponse(
                getReservationQuery.getReservationById(UserId.of(requesterId), ReservationId.of(id)));
    }

    @GetMapping
    public List<ReservationResponse> list(@RequestHeader(UserIdHeader.NAME) UUID requesterId,
                                          @RequestParam(defaultValue = "ACTIVE") ReservationFilter status) {
        return listUserReservationsQuery.listUserReservations(UserId.of(requesterId), status).stream()
                .map(ReservationRestMapper::toResponse).toList();
    }

    // POST and not DELETE: the reservation stays, with another status and perhaps a penalty (doc 04).
    @PostMapping("/{id}/cancel")
    public ReservationResponse cancel(@RequestHeader(UserIdHeader.NAME) UUID requesterId, @PathVariable UUID id) {
        return ReservationRestMapper.toResponse(cancelReservationUseCase.cancelReservation(
                new CancelReservationCommand(UserId.of(requesterId), ReservationId.of(id))));
    }
}
