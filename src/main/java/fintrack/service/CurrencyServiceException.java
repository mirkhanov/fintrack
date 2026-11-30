package fintrack.service;

/** Thrown when exchange rates cannot be fetched, parsed, or found. */
public class CurrencyServiceException extends Exception {

    public CurrencyServiceException(String message) {
        super(message);
    }

    public CurrencyServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
