package se.kth.anderslm.booksdb.model;


public class Rating {
    private int rating;
    private User user;
    public Rating(int rating, User user)
    {
        this.rating = rating;
        this.user = user;
    }
    User getUser()
    {return user;}
    void setUser(User user)
    {this.user = user;}
    int getRating()
    {return rating;}
    void setRating(int rating)
    {this.rating = rating;}
}
