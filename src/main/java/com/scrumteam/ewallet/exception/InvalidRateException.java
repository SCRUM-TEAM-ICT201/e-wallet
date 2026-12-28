package com.scrumteam.ewallet.exception;

/** Exception levée lorsqu'un taux de change est invalide ou introuvable. */
public class InvalidRateException extends RuntimeException {
    public InvalidRateException(String message) {
        super(message);
    }
}
