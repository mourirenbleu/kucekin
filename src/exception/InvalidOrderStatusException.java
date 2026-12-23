package exception;

public class InvalidOrderStatusException extends KucekException {
    public InvalidOrderStatusException(String message) { 
        super(message); 
    }
}