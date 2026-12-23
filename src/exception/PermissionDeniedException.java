package exception;

public class PermissionDeniedException extends KucekException {
    public PermissionDeniedException(String message) { 
        super(message); }
}