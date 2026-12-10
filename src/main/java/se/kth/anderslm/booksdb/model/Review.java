package se.kth.anderslm.booksdb.model;

import java.time.LocalDate;

/**
 * Representation of a review, one row in T_Review.
 * A review has a text and a date, and is written by a user about a book.
 */
public class Review
{
    private final int reviewId;   // rno, the primary key in T_Review
    private final String text;
    private final LocalDate date;
    private final User user;      // the user who wrote the review

    public Review(int reviewId, String text, LocalDate date, User user)
    {
        this.reviewId = reviewId;
        this.text = text;
        this.date = date;
        this.user = user;
    }

    public int getReviewId()
    {
        return reviewId;
    }

    public String getText()
    {
        return text;
    }

    public LocalDate getDate()
    {
        return date;
    }

    public User getUser()
    {
        return user;
    }

    @Override
    public String toString()
    {
        return date + ", " + user + ": " + text;
    }
}
