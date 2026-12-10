package se.kth.anderslm.booksdb.model;

/**
 * The different ways to search for books.
 */
public enum SearchMode {
    Title, ISBN, Author, Rating,Genre;

    /**
     * The text shown in the search box. Rating searches only in the ratings of
     * the user who is logged in, so we call it "My Rating" to make that clear.
     */
    @Override
    public String toString()
    {
        if (this == Rating)
        {
            return "My Rating";
        }
        return name();
    }
}
