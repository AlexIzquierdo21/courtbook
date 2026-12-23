package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Club;

public interface CreateClubUseCase {

    Club createClub(CreateClubCommand command);
}
