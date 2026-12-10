package se.kth.anderslm.booksdb.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Representation of an author, one row in T_Author.
 * Authors are their own entity, because one author can write many books
 * and one book can have many authors (many-to-many via T_Book_Author).
 */
public class Author
{
    private int authorId;   // ano, the primary key in T_Author. -1 if not saved yet
    private String authorName;
    private LocalDate dateOfBirth;
    private User addedBy = null;   // the user who added the author, null if unknown

    public Author(int authorId, String authorName,
                  LocalDate dateOfBirth)
    {
        this.authorId = authorId;
        this.authorName = authorName;
        this.dateOfBirth = dateOfBirth;
    }

    /**
     * Creates an author that is not saved in the database yet (id -1).
     */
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

    /**
     * @return the user who added the author, or null if we don't know
     *         (authors added before the program had login)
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
     * Two authors are the same if they have the same id from the database.
     * If neither of them has an id yet (not saved), we compare name and birth date.
     * Book.addAuthor uses this to avoid adding the same author twice.
     */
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

    /**
     * Must match equals: same id gives the same hash code.
     */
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