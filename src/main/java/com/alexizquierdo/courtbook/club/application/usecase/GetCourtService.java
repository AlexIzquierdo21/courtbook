package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.GetCourtQuery;
import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;

public class GetCourtService implements GetCourtQuery {

    private final CourtRepository courtRepository;

    public GetCourtService(CourtRepository courtRepository) {
        this.courtRepository = courtRepository;
    }

    @Override
    public Court getCourtById(CourtId courtId) {
        return courtRepository.findById(courtId)
                .orElseThrow(() -> new CourtNotFoundException(courtId));
    }
}
