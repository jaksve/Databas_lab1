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

    void addRating (int rating, Book book) throws InsertException;
    
    List<Book> findBooksByTitle(String title) throws SelectException;

    List<Book> findBooksByIsbn(String isbn) throws SelectException;

    List<Book> findBooksByAuthor(String author_name) throws SelectException;

    List<Book> findBooksByGenre(String genre) throws SelectException;

    List<Book> findBooksByRating(int rate) throws SelectException;

    int addBook(Book book) throws InsertException;

    void deleteBook(int bookId);

    //For testing

    List<Author> getAllAuthors() throws SelectException;

    List<Genre> getAllGenres() throws SelectException;

    void rateBook(int bookId, int userId, int rating) throws InsertException;

    // TODO: Add abstract methods for all inserts, deletes and queries mentioned in the assignment
}
