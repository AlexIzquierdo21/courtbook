package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;

public interface GetClubQuery {

    Club getClubById(ClubId clubId);
}
