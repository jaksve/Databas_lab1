package se.kth.anderslm.booksdb.model.exceptions;

import java.io.IOException;

/**
 * Thrown when something could not be deleted from the database.
 * Works the same way as InsertException and SelectException: the implementation
 * catches the SQLException and throws a DeleteException with it as the cause.
 */
public class DeleteException extends IOException {

    public DeleteException(String msg, Exception cause) {
        super(msg, cause);
    }

    public DeleteException(String msg) {
        super(msg);
    }

    public DeleteException() {
        super();
    }
}
