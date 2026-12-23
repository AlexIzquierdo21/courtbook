package com.alexizquierdo.courtbook.club.domain.valueobject;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.shared.domain.Money;

// Both prices always share currency: Money only accepts EUR
public record CourtPricing(Money offPeak, Money peak) {

    public CourtPricing {
        if (offPeak == null || peak == null) {
            throw new ClubDomainException("Court pricing needs an off-peak and a peak price");
        }
    }
}
