package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Club;

import java.util.List;

public interface ListClubsQuery {

    List<Club> listClubs();
}
