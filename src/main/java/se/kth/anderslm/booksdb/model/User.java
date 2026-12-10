package se.kth.anderslm.booksdb.model;

/**
 * Representation of a user, one row in T_User.
 * <p>
 * The password is NOT stored here. It is only sent to the database once, at login,
 * where it is checked against the password hash in T_User.
 */
public class User
{
    private final int userId;      // uno, the primary key in T_User
    private final String username; // used to log in
    private final String name;     // the full name, shown in the program

    public User(int userId, String username, String name)
    {
        this.userId = userId;
        this.username = username;
        this.name = name;
    }

    public int getUserId()
    {
        return userId;
    }

    public String getUsername()
    {
        return username;
    }

    public String getName()
    {
        return name;
    }

    /**
     * The name is shown in the table (the "Added by" column) and in the details.
     */
    @Override
    public String toString()
    {
        return name;
    }
}
