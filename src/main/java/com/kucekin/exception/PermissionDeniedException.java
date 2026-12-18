package com.kucekin.exception;

/** Thrown when the current user's polymorphic permission check fails. */
public class PermissionDeniedException extends KucekException {
    public PermissionDeniedException(String message) { super(message); }
}
