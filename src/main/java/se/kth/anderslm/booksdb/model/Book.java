package se.kth.anderslm.booksdb.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a book, one row in T_Book.
 * <p>
 * The many-to-many relations in the database (T_Book_Author and T_Book_Genre)
 * are stored here as two lists: the authors and the genres of the book.
 * A book can have no authors or genres yet, then the lists are empty (never null).
 *
 * @author anderslm@kth.se
 */
public class Book
{
    private final int bookId;   // bno, the primary key in T_Book. -1 for a book that is not saved yet
    private final String isbn; // should check format
    private final String title;
    private final LocalDate published;
    private final String storyLine = "";

    private final ArrayList<Author> authors;
    private final ArrayList<Genre> genres;

    private int myRating = 0;   // my rating of the book, 1-5. 0 if I haven't rated it
    private User addedBy = null; // the user who added the book, null if unknown

    /**
     * Creates a book with authors and genres. The lists are copied.
     * @param bookId    the id (bno) from the database
     * @param isbn      the ISBN
     * @param title     the title
     * @param published the date the book was published
     * @param authors   the authors of the book
     * @param genres    the genres of the book
     */
    public Book(int bookId, String isbn, String title,
                LocalDate published, List<Author> authors,
                List<Genre> genres)
    {
        this.bookId = bookId;
        this.isbn = isbn;
        this.title = title;
        this.published = published;
        this.authors = new ArrayList<>(authors);
        this.genres = new ArrayList<>(genres);
    }

    /**
     * Creates a book from the database, without authors and genres yet.
     * They are added later with addAuthor and addGenre.
     */
    public Book(int bookId, String isbn, String title,
                LocalDate published)
    {
        this(bookId, isbn, title, published,
                List.of(), List.of());
    }

    /**
     * Creates a new book that is not saved in the database yet (id -1).
     * Used by the "Add book" dialog.
     */
    public Book(String isbn, String title, LocalDate published)
    {
        this(-1, isbn, title, published);
    }

    public int getBookId()
    {
        return bookId;
    }

    public String getIsbn()
    {
        return isbn;
    }

    public String getTitle()
    {
        return title;
    }

    public LocalDate getPublished()
    {
        return published;
    }

    public String getStoryLine()
    {
        return storyLine;
    }

    /**
     * @return a copy of the author list, so the caller can't change the book's own list
     */
    public List<Author> getAuthors()
    {
        return new ArrayList<>(authors);
    }

    /**
     * @return a copy of the genre list, so the caller can't change the book's own list
     */
    public List<Genre> getGenres()
    {
        return new ArrayList<>(genres);
    }

    /**
     * Sets my rating of the book (read from T_User_Rating).
     * "My" rating is the rating of the user who is logged in.
     * @param myRating 1-5, or 0 if I haven't rated the book (or nobody is logged in)
     */
    public void setMyRating(int myRating)
    {
        this.myRating = myRating;
    }

    public int getMyRating()
    {
        return myRating;
    }

    /**
     * @return the user who added the book, or null if we don't know
     *         (books added before the program had login)
     */
    public User getAddedBy()
    {
        return addedBy;
    }

    public void setAddedBy(User addedBy)
    {
        this.addedBy = addedBy;
    }

    /**
     * Text for the Rating column in the table: my rating, for example "4",
     * or an empty cell if I haven't rated the book.
     */
    public String getMyRatingText()
    {
        if (myRating == 0)
        {
            return "";
        }
        return String.valueOf(myRating);
    }

    /**
     * Adds an author, but only if the book doesn't already have it.
     * This matters when we read search results: the same author is on
     * several rows of the ResultSet, but should only be added once.
     * Author.equals decides if two authors are the same.
     */
    public void addAuthor(Author author)
    {
        if (author != null && !hasAuthor(author))
        {
            authors.add(author);
        }
    }

    /**
     * Adds a genre, but only if the book doesn't already have it
     * (same reason as in addAuthor).
     */
    public void addGenre(Genre genre)
    {
        if (genre != null && !hasGenre(genre))
        {
            genres.add(genre);
        }
    }

    public boolean hasAuthor(Author author)
    {
        return authors.contains(author);
    }

    public boolean hasGenre(Genre genre)
    {
        return genres.contains(genre);
    }

    @Override
    public String toString()
    {
        return title + ", " + isbn + ", " + published
                + ", " + authors + ", " + genres;
    }
}