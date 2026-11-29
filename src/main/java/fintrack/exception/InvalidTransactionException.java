package fintrack.exception;

/** Thrown when user input or stored data breaks a business rule. The message is shown to the user as-is. */
public class InvalidTransactionException extends RuntimeException {

    public InvalidTransactionException(String message) {
        super(message);
    }
}
