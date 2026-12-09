package org.example.data;

import java.time.LocalDate;
import java.sql.Date;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Book {
    private final int bookId;
    private final String isbn; // should check format
    private final String title;
    private final LocalDate published;
    private ArrayList<Author> authors;
    private ArrayList<Genre> genres;
    public Book(int bookId, String isbn, String title, LocalDate published, List<Author> authors, List<Genre> genres) {
        this.bookId = bookId;
        this.isbn = isbn;
        this.title = title;
        this.published = published;
        this.authors = new ArrayList<>(authors);
        this.genres = new ArrayList<>(genres);
    }
    public Book(String isbn, String title, LocalDate published) {
        this(-1, isbn, title, published, Collections.emptyList(),Collections.emptyList());
    }
    public int getBookId() {
        return bookId;
    }

    public String getIsbn() {
        return isbn;
    }
    public void addAuthor(Author author)
    {authors.add(author);}
    public void addGenre(Genre genre)
    {genres.add(genre);}
    public String getTitle() {
        return title;
    }


    public LocalDate getPublished() {
        return published;
    }

    public List<Author> getAuthors() {
        return authors;
    }
    public List<Genre> getGenres() {
        return genres;
    }
    boolean hasAuthor (Author author)
    {
        return this.authors.contains(author);
    }
    boolean hasGenre(Genre genre)
    {return this.genres.contains(genre);}

    @Override
    public String toString() {
        return title + ", " + isbn + ", " + published.toString()+", "+authors.toString() + ", "+genres.toString();
    }
    public static class Genre{
        private int genreId;
        private String genreName;
        public Genre(int genreId, String genreName)
        {
            this.genreId = genreId;
            this.genreName=genreName;
        }
        public Genre( String genreName)
        {
            this.genreId = -1;
            this.genreName=genreName;
        }

        public int getGenreId() {
            return genreId;
        }

        public void setGenreId(int genreId) {
            this.genreId = genreId;
        }

        public String getGenreName() {
            return genreName;
        }

        public void setGenreName(String genreName) {
            this.genreName = genreName;
        }
    }
    public static class Author {
        private int authorId;
        private String authorName;
        private LocalDate dateOfBirth;
        public Author(String authorName, LocalDate dateOfBirth)
        {
            this.authorId=-1;
            this.authorName = authorName;
            this.dateOfBirth = dateOfBirth;
        }
        Author(int authorId, String authorName,LocalDate dateOfBirth)
        {
            this.authorId = authorId;
            this.authorName = authorName;
            this.dateOfBirth = dateOfBirth;
        }

        public LocalDate getDateOfBirth() {
            return dateOfBirth;
        }

        public void setDateOfBirth(LocalDate dateOfBirth) {
            this.dateOfBirth = dateOfBirth;
        }

        public String getAuthorName() {
            return authorName;
        }

        public void setAuthorName(String authorName) {
            this.authorName = authorName;
        }

        public int getAuthorId() {
            return authorId;
        }

        public void setAuthorId(int authorId) {
            this.authorId = authorId;
        }
    }
}

