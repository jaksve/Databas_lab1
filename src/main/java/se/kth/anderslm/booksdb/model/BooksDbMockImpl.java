/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package se.kth.anderslm.booksdb.model;

import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.DeleteException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A mock implementation of the IBooksDB interface to demonstrate how to
 * use it together with the user interface.
 * <p>
 * Your implementation should access a real database.
 *
 * @author anderslm@kth.se
 */
public class BooksDbMockImpl implements IBooksDb {

    private final List<Book> books; // the mock "database", remove this later!

    private String serverUrl = "...";
    private Connection connection;

    public BooksDbMockImpl() {
        books = Arrays.asList(DATA);
    }

    @Override
    public void connect() throws ConnectionException {
        // not used in mock implementation
        /*
        this.serverUrl = serverUrl;
        try {
            // try to establish a connection using the DriverManager and serverUrl ...
        } catch (SQLException e) {
            throw new ConnectionException("Could not connect to the database", e);
        }
        */
    }

    @Override
    public List<Book> findBooksByAuthor(String author_name) throws SelectException {
        return List.of();
    }

    @Override
    public List<Book> findBooksByGenre(String genre) throws SelectException {
        return List.of();
    }

    @Override
    public List<Book> findBooksByRating(int rate) throws SelectException {
        return List.of();
    }

    @Override
    public void disconnect() throws ConnectionException {
        // not used in mock implementation
        try {
            if (connection != null) connection.close();
        } catch (SQLException e) {
            throw new ConnectionException("Error on disconnect", e);
        }
    }

    @Override
    public void addRating(int rating, Book book) throws InsertException {

    }

    @Override
    public List<Book> findBooksByTitle(String title)
            throws SelectException {
        List<Book> result = new ArrayList<>();
        title = title.trim().toLowerCase();
        for (Book book : books) {
            if (book.getTitle().toLowerCase().contains(title)) {
                result.add(book);
            }
        }
        return result;
    }

    @Override
    public List<Book> findBooksByIsbn(String isbn) throws SelectException {
        List<Book> result = new ArrayList<>();
        // add check for valid isbn ...
        isbn = isbn.trim().toLowerCase();
        for (Book book : books) {
            if (book.getIsbn().toLowerCase().equals(isbn)) { // exact match
                result.add(book);
            }
        }
        return result;
    }

    @Override
    public int addBook(Book book) throws InsertException {
        // not implemented in mock implementation
        throw new InsertException("addBook is not supported by the mock implementation");
    }

    @Override
    public void deleteBook(int bookId) throws DeleteException {
        // not implemented in mock implementation
        throw new DeleteException("deleteBook is not supported by the mock implementation");
    }

    // mock data, use when testing the user interface and (parts of) the controller
    private static final Book[] DATA = {
            new Book(1, "123456789", "Databases Illuminated", LocalDate.of(2018, 1, 1)),
            new Book(2, "234567891", "Dark Databases", LocalDate.of(1990, 1, 1)),
            new Book(3, "456789012", "The buried giant", LocalDate.of(2001, 1, 1)),
            new Book(4, "567890123", "Never let me go", LocalDate.of(2000, 1, 1)),
            new Book(5, "678901234", "The remains of the day", LocalDate.of(2000, 1, 1)),
            new Book(6, "234567890", "Alias Grace", LocalDate.of(2000, 1, 1)),
            new Book(7, "345678911", "The handmaids tale", LocalDate.of(2000, 1, 1)),
            new Book(8, "345678901", "Shuggie Bain", LocalDate.of(2020, 1, 1)),
            new Book(9, "345678912", "Microserfs", LocalDate.of(1988, 1, 1)),
    };

    @Override
    public List<Author> getAllAuthors() throws SelectException {
        return List.of();
    }

    @Override
    public List<Genre> getAllGenres() throws SelectException {
        return List.of();
    }

    // login, authors and reviews are not supported by the mock implementation

    @Override
    public User login(String username, String password) throws SelectException {
        return null;   // nobody can log in
    }

    @Override
    public void logout() {
    }

    @Override
    public int addAuthor(Author author) throws InsertException {
        throw new InsertException("addAuthor is not supported by the mock implementation");
    }

    @Override
    public void addReview(Book book, String text) throws InsertException {
        throw new InsertException("addReview is not supported by the mock implementation");
    }

    @Override
    public List<Review> findReviewsByBook(Book book) throws SelectException {
        return List.of();
    }
}
