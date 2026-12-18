package com.kucekin.exception;

/** Thrown when login credentials are missing or do not match an active user. */
public class AuthenticationException extends KucekException {
    public AuthenticationException(String message) { super(message); }
}
