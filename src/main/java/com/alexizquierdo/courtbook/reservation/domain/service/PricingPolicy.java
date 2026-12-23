package com.alexizquierdo.courtbook.reservation.domain.service;

import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.shared.domain.Money;

public class PricingPolicy {

    private PricingPolicy() {
    }

    // Only the start counts: a slot that starts off-peak and ends in peak time is off-peak (R5)
    public static Money priceFor(Court court, Club club, TimeSlot slot) {
        return club.isPeak(slot.start()) ? court.getPricing().peak() : court.getPricing().offPeak();
    }
}
