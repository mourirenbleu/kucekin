package exception;

public class KucekException extends RuntimeException {
    public KucekException(String message) { 
        super(message); 
    }
    public KucekException(String message, Throwable cause) { 
        super(message, cause); 
    }
}
