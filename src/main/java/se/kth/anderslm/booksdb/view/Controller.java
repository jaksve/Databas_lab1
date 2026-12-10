package se.kth.anderslm.booksdb.view;

import javafx.application.Platform;
import se.kth.anderslm.booksdb.model.Author;
import se.kth.anderslm.booksdb.model.Book;
import se.kth.anderslm.booksdb.model.Genre;
import se.kth.anderslm.booksdb.model.IBooksDb;
import se.kth.anderslm.booksdb.model.Review;
import se.kth.anderslm.booksdb.model.SearchMode;
import se.kth.anderslm.booksdb.model.User;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.DeleteException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.util.ArrayList;
import java.util.List;

import static javafx.scene.control.Alert.AlertType.*;

/**
 * The controller is responsible for handling user requests and update the view
 * (and in some cases the model).
 * <p>
 * Threads: every call to the database runs in a new background thread
 * (new Thread(...).start()), so the window doesn't freeze while we wait for the database.
 * JavaFX only allows changes to the window from its own thread (the JavaFX Application
 * Thread). So when the background thread is done, it uses Platform.runLater(...) to
 * show the result (update the table or show an alert) on the JavaFX thread.
 * All methods in this class are called from the JavaFX thread (by the view), so the
 * fields below are only changed on the JavaFX thread.
 *
 * @author anderslm@kth.se
 */
public class Controller
{

    private final BooksView booksView; // view
    private final IBooksDb booksDb; // model

    private User loggedInUser = null;   // the user who is logged in, null if nobody

    // the last search, so we can run it again (after a rating, a login or a logout)
    private String lastSearchFor = null;
    private SearchMode lastMode = null;

    public Controller(IBooksDb booksDb, BooksView booksView)
    {
        this.booksDb = booksDb;
        this.booksView = booksView;
    }

    protected void onConnectSelected()
    {
        new Thread(() -> {
            try
            {
                booksDb.connect();
                Platform.runLater(() -> booksView.showAlertAndWait("Connection established", CONFIRMATION));
            }
            catch (ConnectionException ce)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not connect to the database", ERROR));
            }
        }).start();
    }

    protected void onDisconnectSelected()
    {
        new Thread(() -> {
            try
            {
                booksDb.disconnect();
                Platform.runLater(() -> booksView.showAlertAndWait("Disconnected", CONFIRMATION));
            }
            catch (ConnectionException ce)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Error when closing connection", ERROR));
            }
        }).start();
    }

    protected void onExitSelected()
    {
        // Not in a background thread: the connection must be closed
        // before the program ends, so we wait for it here.
        try
        { booksDb.disconnect(); }

        catch (ConnectionException ce)
        { System.err.println(ce.getMessage()); }

        Platform.exit(); // terminate application
    }

    protected void onLoginSelected(String username, String password)
    {
        new Thread(() -> {
            try
            {
                User user = booksDb.login(username, password);
                Platform.runLater(() -> {
                    if (user == null)
                    { booksView.showAlertAndWait("Wrong username or password.", WARNING); }

                    else
                    {
                        loggedInUser = user;
                        booksView.showLoggedInUser(user);
                        searchAgain();   // to show my ratings in the table
                    }
                });
            }
            catch (SelectException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not log in: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    protected void onLogoutSelected()
    {
        new Thread(() -> {
            booksDb.logout();
            Platform.runLater(() -> {
                loggedInUser = null;
                booksView.showLoggedInUser(null);
                searchAgain();   // to remove my ratings from the table
            });
        }).start();
    }

    protected void onSearchSelected(String searchFor, SearchMode mode)
    {
        if (searchFor == null || searchFor.isBlank())
        {
            booksView.showAlertAndWait("Enter a search string!", WARNING);
            return;
        }
        if (mode == SearchMode.Rating && loggedInUser == null)
        {
            booksView.showAlertAndWait("Log in to search in your own ratings.", WARNING);
            return;
        }

        new Thread(() -> {
            try
            {
                List<Book> result = searchInDatabase(searchFor, mode);
                Platform.runLater(() -> showSearchResult(result, searchFor, mode));
            }
            catch (NumberFormatException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Enter a valid rating!", WARNING));
            }
            catch (SelectException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Database error: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    /**
     * Calls the right search method in the model. Runs in the background thread.
     * @throws NumberFormatException if the rating is not a number
     */
    private List<Book> searchInDatabase(String searchFor, SearchMode mode) throws SelectException
    {
        switch (mode)
        {
            case Title:
                return booksDb.findBooksByTitle(searchFor);
            case ISBN:
                return booksDb.findBooksByIsbn(searchFor);
            case Author:
                return booksDb.findBooksByAuthor(searchFor);
            case Rating:
                return booksDb.findBooksByRating(Integer.parseInt(searchFor.trim()));
            case Genre:
                return booksDb.findBooksByGenre(searchFor);
            default:
                return new ArrayList<>();
        }
    }

    /**
     * Shows the result of a search in the table. Runs on the JavaFX thread.
     */
    private void showSearchResult(List<Book> result, String searchFor, SearchMode mode)
    {
        if (result.isEmpty())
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

    /**
     * Runs the last search again, so the table shows the newest data.
     */
    private void searchAgain()
    {
        if (lastSearchFor == null)
        { return; }

        if (lastMode == SearchMode.Rating && loggedInUser == null)
        {
            // after logout there are no "my ratings" to search in
            booksView.displayBooks(new ArrayList<>());
            return;
        }
        onSearchSelected(lastSearchFor, lastMode);
    }

    /**
     * Shows a warning and returns false if nobody is logged in.
     * The menu items are disabled when nobody is logged in, and the model checks
     * this too, but we check it here as well to give a clear message.
     */
    private boolean checkLoggedIn(String whatToDo)
    {
        if (loggedInUser == null)
        {
            booksView.showAlertAndWait("You must be logged in to " + whatToDo + ".", WARNING);
            return false;
        }
        return true;
    }

    /**
     * First loads all authors and genres (in a background thread), then shows the
     * "Add book" dialog, and then saves the new book (in another background thread).
     */
    protected void onAddBookSelected()
    {
        if (!checkLoggedIn("add a book"))
        { return; }

        new Thread(() -> {
            try
            {
                List<Author> authors = booksDb.getAllAuthors();
                List<Genre> genres = booksDb.getAllGenres();

                Platform.runLater(() -> {
                    Book book = booksView.showAddBookDialog(authors, genres);
                    if (book != null)
                    { addBook(book); }
                });
            }
            catch (SelectException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not load authors and genres: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    private void addBook(Book book)
    {
        new Thread(() -> {
            try
            {
                int bookId = booksDb.addBook(book);
                Platform.runLater(() -> booksView.showAlertAndWait("Book added! ID: " + bookId, INFORMATION));
            }
            catch (InsertException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not add book: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    protected void onAddAuthorSelected(Author author)
    {
        if (!checkLoggedIn("add an author"))
        { return; }

        new Thread(() -> {
            try
            {
                int authorId = booksDb.addAuthor(author);
                Platform.runLater(() -> booksView.showAlertAndWait(
                        "Author added! ID: " + authorId + "\nYou can now pick this author when you add a book.", INFORMATION));
            }
            catch (InsertException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not add author: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    protected void onRemoveBookSelected(Book book)
    {
        if (!checkLoggedIn("delete a book"))
        { return; }

        new Thread(() -> {
            try
            {
                booksDb.deleteBook(book.getBookId());
                Platform.runLater(() -> {
                    booksView.removeBookFromTable(book);
                    booksView.showAlertAndWait("\"" + book.getTitle() + "\" was deleted.", INFORMATION);
                });
            }
            catch (DeleteException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not delete book: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    protected void onRateBookSelected(Book book, int rating)
    {
        if (!checkLoggedIn("rate a book"))
        { return; }

        new Thread(() -> {
            try
            {
                booksDb.addRating(rating, book);
                Platform.runLater(() -> {
                    booksView.showAlertAndWait("You rated \"" + book.getTitle() + "\" with " + rating, INFORMATION);
                    searchAgain();   // so the My Rating column shows the new rating
                });
            }
            catch (InsertException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not rate book: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    protected void onReviewBookSelected(Book book, String text)
    {
        if (!checkLoggedIn("write a review"))
        { return; }

        if (text == null || text.isBlank())
        {
            booksView.showAlertAndWait("The review is empty.", WARNING);
            return;
        }

        new Thread(() -> {
            try
            {
                booksDb.addReview(book, text);
                Platform.runLater(() -> booksView.showAlertAndWait(
                        "Your review of \"" + book.getTitle() + "\" was saved.", INFORMATION));
            }
            catch (InsertException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not save review: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    /**
     * Shows details about the selected book: who added it, its authors and its reviews.
     * The authors are already in the Book object, the reviews are loaded from the
     * database in a background thread.
     */
    protected void onBookSelected(Book book)
    {
        new Thread(() -> {
            try
            {
                List<Review> reviews = booksDb.findReviewsByBook(book);
                Platform.runLater(() -> booksView.showAlertAndWait(bookDetails(book, reviews), INFORMATION));
            }
            catch (SelectException e)
            {
                Platform.runLater(() -> booksView.showAlertAndWait("Could not load reviews: " + e.getMessage(), ERROR));
            }
        }).start();
    }

    /**
     * Makes the text for the details alert.
     */
    private String bookDetails(Book book, List<Review> reviews)
    {
        String info = "\"" + book.getTitle() + "\"\n"
                + "Added by: " + nameOrUnknown(book.getAddedBy()) + "\n\n";

        info += "Authors:\n";
        List<Author> authors = book.getAuthors();
        if (authors.isEmpty())
        { info += "No authors registered for this book.\n"; }

        for (Author author : authors)
        {
            info += "Name: " + author.getAuthorName() + "\n"
                    + "Born: " + author.getDateOfBirth() + "\n"
                    + "Author id: " + author.getAuthorId() + "\n"
                    + "Added by: " + nameOrUnknown(author.getAddedBy()) + "\n\n";
        }

        info += "\nReviews:\n";
        if (reviews.isEmpty())
        { info += "No reviews yet."; }

        for (Review review : reviews)
        {
            info += review.getDate() + ", " + review.getUser().getName() + ":\n"
                    + review.getText() + "\n\n";
        }
        return info;
    }

    /**
     * Books and authors added before we had login have no user (null).
     */
    private String nameOrUnknown(User user)
    {
        if (user == null)
        { return "unknown"; }
        return user.getName();
    }
}
