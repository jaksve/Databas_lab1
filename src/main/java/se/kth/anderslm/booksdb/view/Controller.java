package se.kth.anderslm.booksdb.view;

import javafx.application.Platform;
import se.kth.anderslm.booksdb.model.Author;
import se.kth.anderslm.booksdb.model.Book;
import se.kth.anderslm.booksdb.model.Genre;
import se.kth.anderslm.booksdb.model.IBooksDb;
import se.kth.anderslm.booksdb.model.SearchMode;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.util.ArrayList;
import java.util.List;

import static javafx.scene.control.Alert.AlertType.*;

/**
 * The controller is responsible for handling user requests and update the view
 * (and in some cases the model).
 *
 * @author anderslm@kth.se
 */
public class Controller
{

    private final BooksView booksView; // view
    private final IBooksDb booksDb; // model

    // the last search, so we can run it again after a rating to show the new value
    private String lastSearchFor = null;
    private SearchMode lastMode = null;

    public Controller(IBooksDb booksDb, BooksView booksView)
    {
        this.booksDb = booksDb;
        this.booksView = booksView;
    }

    protected void onConnectSelected()
    {
        try
        {
            booksDb.connect();
            // also, enable relevant menu items
            booksView.showAlertAndWait("Connection established", CONFIRMATION);
        }

        catch(ConnectionException ce)
        { booksView.showAlertAndWait("Could not connect to the database", ERROR); }
    }

    protected void onDisconnectSelected() {
        try
        {
            booksDb.disconnect();
            // also, disable relevant menu items
            booksView.showAlertAndWait("Disconnected", CONFIRMATION);
        }

        catch(ConnectionException ce)
        {
            booksView.showAlertAndWait("Error when closing connection", ERROR);
        }
    }

    protected void onExitSelected()
    {
        onDisconnectSelected();
        Platform.exit(); // terminate application
    }

    protected void onSearchSelected(String searchFor, SearchMode mode)
    {
        try
        {
            if (searchFor != null && !searchFor.isBlank())
            {
                List<Book> result = null;

                switch (mode)
                {
                    case Title:
                        result = booksDb.findBooksByTitle(searchFor);
                        break;
                    case ISBN:
                        result = booksDb.findBooksByIsbn(searchFor);
                        break;
                    case Author:
                        result = booksDb.findBooksByAuthor(searchFor);
                        break;

                    case Rating:
                        try
                        { result = booksDb.findBooksByRating(Integer.parseInt(searchFor)); }

                        catch (NumberFormatException e)
                        { booksView.showAlertAndWait("Enter a valid rating!", WARNING); return;}

                        break;

                    case Genre:
                        result = booksDb.findBooksByGenre(searchFor);
                        break;


                    default:
                        result= new ArrayList<>();
                }

                if (result == null || result.isEmpty())
                {
                    booksView.displayBooks(new ArrayList<>()); // don't keep showing the old result
                    booksView.showAlertAndWait("No results found.", INFORMATION);
                }

                else
                {
                    booksView.displayBooks(result);
                    lastSearchFor = searchFor;
                    lastMode = mode;
                }
            }

            else
            { booksView.showAlertAndWait("Enter a search string!", WARNING); }
        }

        catch (Exception e)
        { booksView.showAlertAndWait("Database error: " + e.getMessage(), ERROR);}
    }

    protected void onAddBookSelected(Book book)
    {
        try
        {
            int bookId = booksDb.addBook(book);

            booksView.showAlertAndWait("Book added! ID: " + bookId, INFORMATION);
        }
        catch (InsertException e)
        {booksView.showAlertAndWait("Could not add book: " + e.getMessage(), ERROR);
        }
    }

    protected void onRateBookSelected(Book book, int rating)
    {
        try
        {
            booksDb.addRating(rating, book);
            booksView.showAlertAndWait("You rated \"" + book.getTitle() + "\" with " + rating, INFORMATION);

            // run the last search again, so the Rating column shows the new rating
            if (lastSearchFor != null)
            { onSearchSelected(lastSearchFor, lastMode); }
        }
        catch (InsertException e)
        { booksView.showAlertAndWait("Could not rate book: " + e.getMessage(), ERROR); }
    }

    /**
     * Shows detailed information about the authors of the selected book.
     */
    protected void onBookSelected(Book book)
    {
        String info = "Authors of \"" + book.getTitle() + "\":\n\n";

        List<Author> authors = book.getAuthors();
        if (authors.isEmpty())
        { info += "No authors registered for this book."; }

        for (Author author : authors)
        {
            info += "Name: " + author.getAuthorName() + "\n"
                    + "Born: " + author.getDateOfBirth() + "\n"
                    + "Author id: " + author.getAuthorId() + "\n\n";
        }

        booksView.showAlertAndWait(info, INFORMATION);
    }

    /**
     * Gets all authors from the database, used in the "Add book" dialog.
     * Returns an empty list if something goes wrong.
     */
    protected List<Author> getAllAuthors()
    {
        try
        { return booksDb.getAllAuthors(); }

        catch (SelectException e)
        {
            booksView.showAlertAndWait("Could not load authors: " + e.getMessage(), ERROR);
            return new ArrayList<>();
        }
    }

    /**
     * Gets all genres from the database, used in the "Add book" dialog.
     * Returns an empty list if something goes wrong.
     */
    protected List<Genre> getAllGenres()
    {
        try
        { return booksDb.getAllGenres(); }

        catch (SelectException e)
        {
            booksView.showAlertAndWait("Could not load genres: " + e.getMessage(), ERROR);
            return new ArrayList<>();
        }
    }
}
