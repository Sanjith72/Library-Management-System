package exceptions;

/**
 * InvalidLoginException — thrown when login credentials are incorrect.
 *
 * Purpose  : Separates authentication failures from generic exceptions,
 *            enabling specific catch blocks and targeted error messages.
 * Methods  : Inherits all Exception methods; adds no extra state.
 * Role     : Thrown by UserService.login() when username is not found
 *            or the password hash does not match the stored hash.
 */
public class InvalidLoginException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Creates the exception with a descriptive message. */
    public InvalidLoginException(String message) {
        super(message);
    }

    /** Wraps another throwable as the root cause. */
    public InvalidLoginException(String message, Throwable cause) {
        super(message, cause);
    }
}
