package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.Duration;

public record CreateCourtCommand(UserId requesterId, ClubId clubId, String name, Sport sport,
                                 Duration slotDuration, Money offPeak, Money peak) {
}
