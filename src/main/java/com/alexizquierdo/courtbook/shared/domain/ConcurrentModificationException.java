package com.alexizquierdo.courtbook.shared.domain;

// Not java.util.ConcurrentModificationException: an optimistic-lock conflict between two transactions (doc 03).
public class ConcurrentModificationException extends DomainException {

    public ConcurrentModificationException() {
        super("CONCURRENT_MODIFICATION", "The resource was modified by another request; try again");
    }
}
