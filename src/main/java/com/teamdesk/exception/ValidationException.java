package com.teamdesk.exception;

/** Thrown when the user enters something invalid. The message is shown to the user. */
public class ValidationException extends Exception {

    public ValidationException(String message) {
        super(message);
    }
}
