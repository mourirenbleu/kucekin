package com.kucekin.exception;

/** Thrown when user input does not satisfy a service-layer validation rule. */
public class ValidationException extends KucekException {
    public ValidationException(String message) { super(message); }
}
