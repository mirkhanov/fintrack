package fintrack.exception;

/** Wraps SQLException/IOException so upper layers do not depend on JDBC or file APIs. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
