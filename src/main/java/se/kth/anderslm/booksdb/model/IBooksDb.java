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
 * <p>
 * The Controller only knows this interface, not the class that implements it.
 * So we can switch between BooksDbPostgreSQLImpl (the real database) and
 * BooksDbMockImpl (fake data for testing the GUI) in Main, without changing
 * the Controller or the View.
 * <p>
 * Every method returns Java objects (Book, Author, Genre), never a ResultSet,
 * so the rest of the program doesn't need to know anything about SQL.
 * <p>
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
     * @throws ConnectionException if the connection could not be opened
     */
    void connect() throws ConnectionException;

    /**
     * Close the connection to the database.
     * @throws ConnectionException if the connection could not be closed
     */
    void disconnect() throws ConnectionException;

    /**
     * Give a book a rating.
     * @param rating the rating, 1-5
     * @param book   the book to rate
     * @throws InsertException if the rating could not be saved
     */
    void addRating (int rating, Book book) throws InsertException;

    /**
     * Find books whose title contains the given text (not case sensitive).
     * @param title the text to search for
     * @return the matching books, with authors and genres, or an empty list
     * @throws SelectException if the query fails
     */
    List<Book> findBooksByTitle(String title) throws SelectException;

    /**
     * Find books whose ISBN contains the given text.
     * @param isbn the text to search for
     * @return the matching books, with authors and genres, or an empty list
     * @throws SelectException if the query fails
     */
    List<Book> findBooksByIsbn(String isbn) throws SelectException;

    /**
     * Find books written by an author whose name contains the given text.
     * @param author_name the text to search for
     * @return the matching books, with authors and genres, or an empty list
     * @throws SelectException if the query fails
     */
    List<Book> findBooksByAuthor(String author_name) throws SelectException;

    /**
     * Find books with a genre whose name contains the given text.
     * @param genre the text to search for
     * @return the matching books, with authors and genres, or an empty list
     * @throws SelectException if the query fails
     */
    List<Book> findBooksByGenre(String genre) throws SelectException;

    /**
     * Find books that the current user has given exactly this rating.
     * In grade G there is no login, so the current user is 'Guest'.
     * @param rate the rating to search for, 1-5
     * @return the matching books, with authors and genres, or an empty list
     * @throws SelectException if the query fails
     */
    List<Book> findBooksByRating(int rate) throws SelectException;

    /**
     * Add a new book with its authors and genres. This is done as one
     * transaction: either everything is saved, or nothing.
     * @param book the new book, with at least one author and one genre
     * @return the id the database gave the new book
     * @throws InsertException if the book could not be saved
     */
    int addBook(Book book) throws InsertException;

    /**
     * Delete a book. Not used yet (part of grade VG).
     * @param bookId the id of the book to delete
     */
    void deleteBook(int bookId);

    /**
     * All authors in the database, used when adding a book.
     * @return all authors, or an empty list
     * @throws SelectException if the query fails
     */
    List<Author> getAllAuthors() throws SelectException;

    /**
     * All genres in the database, used when adding a book.
     * @return all genres, or an empty list
     * @throws SelectException if the query fails
     */
    List<Genre> getAllGenres() throws SelectException;
}
