package com.alexizquierdo.courtbook.club.application.port.in;

import com.alexizquierdo.courtbook.club.domain.model.Court;

public interface CreateCourtUseCase {

    Court createCourt(CreateCourtCommand command);
}
