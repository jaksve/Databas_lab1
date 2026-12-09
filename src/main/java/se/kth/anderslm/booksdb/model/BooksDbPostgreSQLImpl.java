package se.kth.anderslm.booksdb.model;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

public class BooksDbPostgreSQLImpl implements IBooksDb
{
    private String database = "library_db";
    private String serverURL = "jdbc:postgresql://localhost:5432/" + database + "?UseClientEnc=UTF8";
    private String password = "676767";
    private String username = "postgres";

    private Connection connection = null;

    @Override
    public void connect() throws ConnectionException
    {
        try
        {
            if (connection == null || connection.isClosed())
             { connection = DriverManager.getConnection(serverURL,username,password);}
        }

        catch (SQLException e)
        { throw new ConnectionException("Can't connect to server.", e); }

    }

    @Override
    public void disconnect() throws ConnectionException
    {
        try
        {
            if(connection != null)
            {connection.close();
            connection = null;}
        }

        catch(SQLException e)
        { throw new ConnectionException("Can't disconnet.", e); }

    }

    @Override
    public List<Book> findBooksByTitle(String title) throws SelectException {
        return List.of();
    }

    @Override
    public List<Book> findBooksByIsbn(String isbn) throws SelectException {
        return List.of();
    }
}
