package com.alexizquierdo.courtbook.user.application.port.in;

public record AcceptInvitationCommand(String token, String firstName, String lastName, String plainPassword) {

    // Records print every field by default; keep the password out of logs.
    @Override
    public String toString() {
        return "AcceptInvitationCommand[token=***]" + ", firstName=" + firstName + ", lastName=" + lastName
                + ", plainPassword=***]";
    }
}
