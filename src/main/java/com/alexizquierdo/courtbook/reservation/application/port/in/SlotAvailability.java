package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.shared.domain.Money;

public record SlotAvailability(TimeSlot slot, boolean free, Money price, boolean peak) {
}
