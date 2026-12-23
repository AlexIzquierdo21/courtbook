package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

public record DeactivateCourtCommand(UserId requesterId, CourtId courtId) {
}
