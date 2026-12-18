package com.kucekin.exception;

/** Base type for expected, user-facing Kucek.in business errors. */
public class KucekException extends RuntimeException {
    public KucekException(String message) { super(message); }
    public KucekException(String message, Throwable cause) { super(message, cause); }
}
