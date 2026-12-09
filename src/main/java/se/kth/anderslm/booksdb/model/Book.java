package se.kth.anderslm.booksdb.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Representation of a book.
 *
 * @author anderslm@kth.se
 */
public class Book
{
    private final int bookId;
    private final String isbn; // should check format
    private final String title;
    private final LocalDate published;
    private final String storyLine = "";

    private final ArrayList<Author> authors;
    private final ArrayList<Genre> genres;
    private ArrayList <Rating> ratings;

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

    public Book(int bookId, String isbn, String title,
                LocalDate published)
    {
        this(bookId, isbn, title, published,
                List.of(), List.of());
    }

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

    public List<Author> getAuthors()
    {
        return new ArrayList<>(authors);
    }

    public List<Genre> getGenres()
    {
        return new ArrayList<>(genres);
    }

    public void addAuthor(Author author)
    {
        if (author != null && !hasAuthor(author))
        {
            authors.add(author);
        }
    }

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