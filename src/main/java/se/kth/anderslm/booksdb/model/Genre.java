package se.kth.anderslm.booksdb.model;

import java.util.Objects;

/**
 * Representation of a book genre.
 */
public class Genre
{
    private int genreId;
    private String genreName;

    public Genre(int genreId, String genreName)
    {
        this.genreId = genreId;
        this.genreName = genreName;
    }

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