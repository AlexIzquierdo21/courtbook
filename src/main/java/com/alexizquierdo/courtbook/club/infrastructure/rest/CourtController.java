package com.alexizquierdo.courtbook.club.infrastructure.rest;

import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.ListCourtsQuery;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.CourtResponse;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.CreateCourtRequest;
import com.alexizquierdo.courtbook.club.infrastructure.rest.mapper.CourtRestMapper;
import com.alexizquierdo.courtbook.shared.infrastructure.rest.UserIdHeader;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CourtController {

    private final CreateCourtUseCase createCourtUseCase;
    private final DeactivateCourtUseCase deactivateCourtUseCase;
    private final ListCourtsQuery listCourtsQuery;

    public CourtController(CreateCourtUseCase createCourtUseCase, DeactivateCourtUseCase deactivateCourtUseCase,
                           ListCourtsQuery listCourtsQuery) {
        this.createCourtUseCase = createCourtUseCase;
        this.deactivateCourtUseCase = deactivateCourtUseCase;
        this.listCourtsQuery = listCourtsQuery;
    }

    // Admin endpoint: the use case checks the role of X-User-Id (ADMIN_REQUIRED).
    // No Location header: the contract has no GET for a single court.
    @PostMapping("/clubs/{clubId}/courts")
    @ResponseStatus(HttpStatus.CREATED)
    public CourtResponse create(@RequestHeader(UserIdHeader.NAME) UUID requesterId,
                                @PathVariable UUID clubId,
                                @Valid @RequestBody CreateCourtRequest request) {
        return CourtRestMapper.toResponse(
                createCourtUseCase.createCourt(CourtRestMapper.toCommand(requesterId, clubId, request)));
    }

    @GetMapping("/clubs/{clubId}/courts")
    public List<CourtResponse> list(@PathVariable UUID clubId) {
        return listCourtsQuery.listCourts(ClubId.of(clubId)).stream().map(CourtRestMapper::toResponse).toList();
    }

    // Admin endpoint. Idempotent: deactivating twice is also a 200.
    @PostMapping("/courts/{courtId}/deactivate")
    public CourtResponse deactivate(@RequestHeader(UserIdHeader.NAME) UUID requesterId, @PathVariable UUID courtId) {
        return CourtRestMapper.toResponse(deactivateCourtUseCase.deactivateCourt(
                new DeactivateCourtCommand(UserId.of(requesterId), CourtId.of(courtId))));
    }
}
