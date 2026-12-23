package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;

import java.util.List;

public interface ListCourtsQuery {

    List<Court> listCourts(ClubId clubId);
}
