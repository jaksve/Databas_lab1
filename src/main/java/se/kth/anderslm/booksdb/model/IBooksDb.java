package se.kth.anderslm.booksdb.model;

import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.DeleteException;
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
 * Every method returns Java objects (Book, Author, Genre, User, Review), never a
 * ResultSet, so the rest of the program doesn't need to know anything about SQL.
 * <p>
 * The model remembers who is logged in (see login and logout). Searching works
 * for everyone, but adding, deleting, rating and reviewing need a logged in user.
 * They are saved for that user.
 * <p>
 * NB! The methods in the implementation must catch the SQL/MongoDBExceptions thrown
 * by the underlying driver, wrap in a Connection/Insert/Select/DeleteException and re-throw the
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
     * Log in. If the username and password are right, the model remembers the user
     * until logout, and everything the user adds is saved for this user.
     * @param username the username
     * @param password the password, in plain text (it is checked by the database)
     * @return the user, or null if the username or password is wrong
     * @throws SelectException if the query fails
     */
    User login(String username, String password) throws SelectException;

    /**
     * Log out. After this, nobody is logged in.
     */
    void logout();

    /**
     * Give a book a rating, as the user who is logged in.
     * A user can only have one rating per book, a new rating replaces the old one.
     * @param rating the rating, 1-5
     * @param book   the book to rate
     * @throws InsertException if nobody is logged in, or the rating could not be saved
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
     * Find books that the user who is logged in has given exactly this rating.
     * @param rate the rating to search for, 1-5
     * @return the matching books, with authors and genres, or an empty list
     *         (always empty if nobody is logged in)
     * @throws SelectException if the query fails
     */
    List<Book> findBooksByRating(int rate) throws SelectException;

    /**
     * Add a new book with its authors and genres, as the user who is logged in.
     * This is done as one transaction: either everything is saved, or nothing.
     * @param book the new book, with at least one author and one genre
     * @return the id the database gave the new book
     * @throws InsertException if nobody is logged in, or the book could not be saved
     */
    int addBook(Book book) throws InsertException;

    /**
     * Add a new author, as the user who is logged in.
     * @param author the new author, with name and birth date
     * @return the id the database gave the new author
     * @throws InsertException if nobody is logged in, or the author could not be saved
     */
    int addAuthor(Author author) throws InsertException;

    /**
     * Delete a book, together with its links to authors and genres, its ratings
     * and its reviews. This is done as one transaction. The authors and genres
     * themselves are not deleted.
     * @param bookId the id of the book to delete
     * @throws DeleteException if nobody is logged in, or the book could not be deleted
     */
    void deleteBook(int bookId) throws DeleteException;

    /**
     * Write a review of a book, as the user who is logged in. The date is today.
     * @param book the book
     * @param text the text of the review
     * @throws InsertException if nobody is logged in, or the review could not be saved
     */
    void addReview(Book book, String text) throws InsertException;

    /**
     * All reviews of a book, oldest first, with the user who wrote each one.
     * @param book the book
     * @return the reviews, or an empty list
     * @throws SelectException if the query fails
     */
    List<Review> findReviewsByBook(Book book) throws SelectException;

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
