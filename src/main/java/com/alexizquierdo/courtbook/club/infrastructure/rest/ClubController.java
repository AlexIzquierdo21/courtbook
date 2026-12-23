package com.alexizquierdo.courtbook.club.infrastructure.rest;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.in.ListClubsQuery;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.ClubResponse;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.CreateClubRequest;
import com.alexizquierdo.courtbook.club.infrastructure.rest.mapper.ClubRestMapper;
import com.alexizquierdo.courtbook.shared.infrastructure.rest.UserIdHeader;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ClubController.BASE_PATH)
public class ClubController {

    static final String BASE_PATH = "/api/v1/clubs";

    private final CreateClubUseCase createClubUseCase;
    private final GetClubQuery getClubQuery;
    private final ListClubsQuery listClubsQuery;

    public ClubController(CreateClubUseCase createClubUseCase, GetClubQuery getClubQuery,
                          ListClubsQuery listClubsQuery) {
        this.createClubUseCase = createClubUseCase;
        this.getClubQuery = getClubQuery;
        this.listClubsQuery = listClubsQuery;
    }

    // Admin endpoint: the use case checks the role of X-User-Id (ADMIN_REQUIRED).
    @PostMapping
    public ResponseEntity<ClubResponse> create(@RequestHeader(UserIdHeader.NAME) UUID requesterId,
                                               @Valid @RequestBody CreateClubRequest request) {
        Club club = createClubUseCase.createClub(ClubRestMapper.toCommand(requesterId, request));
        return ResponseEntity.created(URI.create(BASE_PATH + "/" + club.getId().value()))
                .body(ClubRestMapper.toResponse(club));
    }

    @GetMapping
    public List<ClubResponse> list() {
        return listClubsQuery.listClubs().stream().map(ClubRestMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ClubResponse getById(@PathVariable UUID id) {
        return ClubRestMapper.toResponse(getClubQuery.getClubById(ClubId.of(id)));
    }
}
