package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;

import java.time.LocalDate;
import java.util.List;

public interface GetAvailabilityQuery {

    List<SlotAvailability> getAvailability(CourtId courtId, LocalDate date);
}
