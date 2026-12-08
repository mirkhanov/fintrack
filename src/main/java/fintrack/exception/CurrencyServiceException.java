package fintrack.exception;

/** Thrown when exchange rates cannot be fetched or parsed (no internet, API down, bad response). */
public class CurrencyServiceException extends Exception {

    public CurrencyServiceException(String message) {
        super(message);
    }

    public CurrencyServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
