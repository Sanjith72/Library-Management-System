package exceptions;

/**
 * InvalidInputException — thrown when form/field validation fails.
 *
 * Purpose  : Provides a specific exception type for input-validation errors
 *            so the UI layer can show targeted, user-friendly messages.
 * Methods  : Inherits all Exception methods.
 * Role     : Thrown by PasswordUtil.validate(), service-layer checks, and
 *            any place where blank or malformed user input is detected.
 */
public class InvalidInputException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Creates the exception with a descriptive validation message. */
    public InvalidInputException(String message) {
        super(message);
    }

    /** Wraps another throwable as the root cause. */
    public InvalidInputException(String message, Throwable cause) {
        super(message, cause);
    }
}
