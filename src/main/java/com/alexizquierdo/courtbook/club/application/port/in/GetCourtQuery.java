package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;

public interface GetCourtQuery {

    Court getCourtById(CourtId courtId);
}
