package com.alexizquierdo.courtbook.user.application.port.out;

import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;

public interface InvitationTokenGenerator {

    String newToken();

    InvitationTokenHash hash(String token);
}
