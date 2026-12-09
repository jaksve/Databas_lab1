package se.kth.anderslm.booksdb.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Representation of an author.
 */
public class Author
{
    private int authorId;
    private String authorName;
    private LocalDate dateOfBirth;

    public Author(int authorId, String authorName,
                  LocalDate dateOfBirth)
    {
        this.authorId = authorId;
        this.authorName = authorName;
        this.dateOfBirth = dateOfBirth;
    }

    public Author(String authorName, LocalDate dateOfBirth)
    {
        this(-1, authorName, dateOfBirth);
    }

    public int getAuthorId()
    {
        return authorId;
    }

    public void setAuthorId(int authorId)
    {
        this.authorId = authorId;
    }

    public String getAuthorName()
    {
        return authorName;
    }

    public void setAuthorName(String authorName)
    {
        this.authorName = authorName;
    }

    public LocalDate getDateOfBirth()
    {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth)
    {
        this.dateOfBirth = dateOfBirth;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }

        if (!(obj instanceof Author other))
        {
            return false;
        }

        if (authorId > 0 || other.authorId > 0)
        {
            return authorId > 0
                    && authorId == other.authorId;
        }

        return Objects.equals(authorName, other.authorName)
                && Objects.equals(dateOfBirth, other.dateOfBirth);
    }

    @Override
    public int hashCode()
    {
        if (authorId > 0)
        {
            return Integer.hashCode(authorId);
        }

        return Objects.hash(authorName, dateOfBirth);
    }

    @Override
    public String toString()
    {
        return authorName;
    }
}