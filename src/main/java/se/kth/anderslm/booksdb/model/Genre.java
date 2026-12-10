package se.kth.anderslm.booksdb.model;

import java.util.Objects;

/**
 * Representation of a book genre, one row in T_Genre.
 * A book can have many genres and a genre can belong to many books
 * (many-to-many via T_Book_Genre).
 */
public class Genre
{
    private int genreId;   // gno, the primary key in T_Genre. -1 if not saved yet
    private String genreName;

    public Genre(int genreId, String genreName)
    {
        this.genreId = genreId;
        this.genreName = genreName;
    }

    /**
     * Creates a genre that is not saved in the database yet (id -1).
     */
    public Genre(String genreName)
    {
        this(-1, genreName);
    }

    public int getGenreId()
    {
        return genreId;
    }

    public void setGenreId(int genreId)
    {
        this.genreId = genreId;
    }

    public String getGenreName()
    {
        return genreName;
    }

    public void setGenreName(String genreName)
    {
        this.genreName = genreName;
    }

    /**
     * Two genres are the same if they have the same id from the database.
     * If neither of them has an id yet, we compare the names.
     * Book.addGenre uses this to avoid adding the same genre twice.
     */
    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }

        if (!(obj instanceof Genre other))
        {
            return false;
        }

        if (genreId > 0 || other.genreId > 0)
        {
            return genreId > 0
                    && genreId == other.genreId;
        }

        return Objects.equals(genreName, other.genreName);
    }

    @Override
    public int hashCode()
    {
        if (genreId > 0)
        {
            return Integer.hashCode(genreId);
        }

        return Objects.hashCode(genreName);
    }

    @Override
    public String toString()
    {
        return genreName;
    }
}