package com.kucekin.exception;

/** Thrown for a non-sequential order transition or pickup before payment. */
public class InvalidOrderStatusException extends KucekException {
    public InvalidOrderStatusException(String message) { super(message); }
}
