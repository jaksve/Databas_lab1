package se.kth.anderslm.booksdb.model;

import java.time.LocalDate;
import java.sql.Date;

/**
 * Representation of a book.
 *
 * @author anderslm@kth.se
 */
public class Book {

    private final int bookId;
    private final String isbn; // should check format
    private final String title;
    private final LocalDate published;
    private final String storyLine = "";
    // TODO: 
    // Add authors, as a separate class(!), and corresponding methods, to your implementation
    // as well, i.e. "private ArrayList<Author> authors;"

    public Book(int bookId, String isbn, String title, LocalDate published) {
        this.bookId = bookId;
        this.isbn = isbn;
        this.title = title;
        this.published = published;
    }

    public Book(String isbn, String title, LocalDate published) {
        this(-1, isbn, title, published);
    }

    public int getBookId() {
        return bookId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getPublished() {
        return published;
    }

    public String getStoryLine() {
        return storyLine;
    }

    @Override
    public String toString() {
        return title + ", " + isbn + ", " + published.toString();
    }
}
