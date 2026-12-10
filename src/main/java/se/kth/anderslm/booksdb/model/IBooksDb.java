package se.kth.anderslm.booksdb.model;

import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.util.List;

/**
 * This interface declares methods for querying a Books database.
 * Different implementations of this interface handles the connection and
 * queries to a specific DBMS and database, for example a MySQL or a MongoDB
 * database.
 *
 * NB! The methods in the implementation must catch the SQL/MongoDBExceptions thrown
 * by the underlying driver, wrap in a Connection/Insert/SelectException and re-throw the
 * latter exception. This way the interface is the same for both implementations, because the
 * exception type in the method signatures is the same. More info in the mentioned exception classes.
 * 
 * @author anderslm@kth.se
 */
public interface IBooksDb {
    
    /**
     * Connect to the database.
     * @return true on successful connection
     */
    void connect() throws ConnectionException;
    
    void disconnect() throws ConnectionException;

    /**
     * Give a book a rating (1-5).
     */
    void addRating (int rating, Book book) throws InsertException;

    /**
     * Find books whose title contains the given text (case insensitive).
     */
    List<Book> findBooksByTitle(String title) throws SelectException;

    /**
     * Find books whose isbn contains the given text.
     */
    List<Book> findBooksByIsbn(String isbn) throws SelectException;

    /**
     * Find books written by an author whose name contains the given text.
     */
    List<Book> findBooksByAuthor(String author_name) throws SelectException;

    /**
     * Find books with a genre whose name contains the given text.
     */
    List<Book> findBooksByGenre(String genre) throws SelectException;

    /**
     * Find books that have been given the rating rate.
     */
    List<Book> findBooksByRating(int rate) throws SelectException;

    /**
     * Add a new book with its authors and genres (one transaction).
     * @return the id of the new book
     */
    int addBook(Book book) throws InsertException;

    void deleteBook(int bookId);

    /**
     * All authors in the database, used when adding a book.
     */
    List<Author> getAllAuthors() throws SelectException;

    /**
     * All genres in the database, used when adding a book.
     */
    List<Genre> getAllGenres() throws SelectException;
}
