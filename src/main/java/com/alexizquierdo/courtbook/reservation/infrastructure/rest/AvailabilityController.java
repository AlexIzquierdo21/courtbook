package com.alexizquierdo.courtbook.reservation.infrastructure.rest;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetAvailabilityQuery;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto.AvailabilityResponse;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.mapper.AvailabilityRestMapper;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

// In reservation and not in club, although the path starts with /courts: only reservation knows what is booked.
@RestController
public class AvailabilityController {

    private final GetAvailabilityQuery getAvailabilityQuery;

    public AvailabilityController(GetAvailabilityQuery getAvailabilityQuery) {
        this.getAvailabilityQuery = getAvailabilityQuery;
    }

    // Public endpoint: no X-User-Id. A pattern and not ISO.DATE, which accepts a zone and drops it (doc 04).
    @GetMapping("/api/v1/courts/{courtId}/availability")
    public AvailabilityResponse get(@PathVariable UUID courtId,
                                    @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        return AvailabilityRestMapper.toResponse(courtId, date,
                getAvailabilityQuery.getAvailability(CourtId.of(courtId), date));
    }
}
