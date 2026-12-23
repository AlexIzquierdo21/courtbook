package com.alexizquierdo.courtbook.reservation.infrastructure.rest.mapper;

import com.alexizquierdo.courtbook.reservation.application.port.in.SlotAvailability;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto.AvailabilityResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class AvailabilityRestMapper {

    private AvailabilityRestMapper() {
    }

    public static AvailabilityResponse toResponse(UUID courtId, LocalDate date, List<SlotAvailability> slots) {
        return new AvailabilityResponse(courtId, date, slots.stream().map(AvailabilityRestMapper::toSlot).toList());
    }

    private static AvailabilityResponse.Slot toSlot(SlotAvailability availability) {
        return new AvailabilityResponse.Slot(
                availability.slot().start(),
                availability.slot().end(),
                availability.free(),
                availability.peak(),
                availability.price().amount().toPlainString()
        );
    }
}
