package se.kth.anderslm.booksdb.view;

import javafx.application.Platform;
import se.kth.anderslm.booksdb.model.Book;
import se.kth.anderslm.booksdb.model.IBooksDb;
import se.kth.anderslm.booksdb.model.SearchMode;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;

import java.util.ArrayList;
import java.util.List;

import static javafx.scene.control.Alert.AlertType.*;

/**
 * The controller is responsible for handling user requests and update the view
 * (and in some cases the model).
 *
 * @author anderslm@kth.se
 */
public class Controller {

    private final BooksView booksView; // view
    private final IBooksDb booksDb; // model

    public Controller(IBooksDb booksDb, BooksView booksView) {
        this.booksDb = booksDb;
        this.booksView = booksView;
    }

    protected void onConnectSelected() {
        try {
            booksDb.connect();
            // also, enable relevant menu items
            booksView.showAlertAndWait(
                    "Fake connection established\nA real connection is note yet implemented", CONFIRMATION);
        }
        catch(ConnectionException ce) {
            booksView.showAlertAndWait("Could not connect to the database", ERROR);
        }
    }

    protected void onDisconnectSelected() {
        try {
            booksDb.connect();
            // also, disable relevant menu items
            booksView.showAlertAndWait("The fake connection is closed", CONFIRMATION);
        }
        catch(ConnectionException ce) {
            booksView.showAlertAndWait("Error when closing connection", ERROR);
        }
    }

    protected void onExitSelected() {
        onDisconnectSelected();
        Platform.exit(); // terminate application
    }

    protected void onSearchSelected(String searchFor, SearchMode mode) {
        try {
            if (searchFor != null && searchFor.length() > 1) {
                List<Book> result = null;
                switch (mode) {
                    case Title:
                        result = booksDb.findBooksByTitle(searchFor);
                        break;
                    case ISBN:
                        result = booksDb.findBooksByIsbn(searchFor);
                        break;
                    case Author:
                        result = booksDb.findBooksByAuthor(searchFor);
                        break;
                    default:
                        result= new ArrayList<>();
                }
                if (result == null || result.isEmpty()) {
                    booksView.showAlertAndWait(
                            "No results found.", INFORMATION);
                } else {
                    booksView.displayBooks(result);
                }
            } else {
                booksView.showAlertAndWait(
                        "Enter a search string!", WARNING);
            }
        } catch (Exception e) {
            booksView.showAlertAndWait("Database error.",ERROR);
        }
    }

    // TODO:
    // Add methods for all types of user interaction
}
