package se.kth.anderslm.booksdb.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import se.kth.anderslm.booksdb.model.Book;
import se.kth.anderslm.booksdb.model.IBooksDb;
import se.kth.anderslm.booksdb.model.SearchMode;

import se.kth.anderslm.booksdb.model.Author;
import se.kth.anderslm.booksdb.model.Genre;
import se.kth.anderslm.booksdb.model.User;

import java.time.LocalDate;
import java.util.List;


/**
 * The main pane for the view, extending VBox and including the menus. An
 * internal BorderPane holds the TableView for books and a search utility.
 *
 * @author anderslm@kth.se
 */

public class BooksView extends VBox
{

    private TableView<Book> booksTable;
    private ObservableList<Book> booksInTable; // the data backing the table view

    private ComboBox<SearchMode> searchModeBox;
    private TextField searchField;
    private Button searchButton;
    private Label userLabel;   // shows who is logged in

    private MenuBar menuBar;

    // menu items that are only enabled when someone is logged in (or logged out)
    private MenuItem loginItem;
    private MenuItem logoutItem;
    private MenuItem addItem;
    private MenuItem addAuthorItem;
    private MenuItem removeItem;
    private MenuItem rateItem;
    private MenuItem reviewItem;

    public BooksView(IBooksDb booksDb) {
        final Controller controller = new Controller(booksDb, this);
        this.init(controller);
    }

    /**
     * Display a new set of books, e.g. from a database select, in the
     * booksTable table view.
     *
     * @param books the books to display
     */
    public void displayBooks(List<Book> books) {
        booksInTable.clear();
        booksInTable.addAll(books);
    }

    /**
     * Removes a book from the table, after it was deleted from the database.
     */
    public void removeBookFromTable(Book book) {
        booksInTable.remove(book);
    }

    /**
     * Shows who is logged in, and enables the menu items that need a login.
     * @param user the user who is logged in, or null if nobody is
     */
    public void showLoggedInUser(User user) {
        boolean loggedIn = user != null;

        if (loggedIn) {
            userLabel.setText("Logged in as " + user.getName() + " (" + user.getUsername() + ")");
        } else {
            userLabel.setText("Not logged in");
        }

        loginItem.setDisable(loggedIn);
        logoutItem.setDisable(!loggedIn);
        addItem.setDisable(!loggedIn);
        addAuthorItem.setDisable(!loggedIn);
        removeItem.setDisable(!loggedIn);
        rateItem.setDisable(!loggedIn);
        reviewItem.setDisable(!loggedIn);
    }

    /**
     * Notify user on input error or exceptions.
     *
     * @param msg  the message
     * @param type types: INFORMATION, WARNING et c.
     */
    protected void showAlertAndWait(String msg, Alert.AlertType type) {
        // types: INFORMATION, WARNING et c.
        Alert alert = new Alert(type, msg);
        alert.setResizable(true);   // the book details can be long
        alert.showAndWait();
    }

    void init(Controller controller) {

        booksInTable = FXCollections.observableArrayList();

        // init views and event handlers
        initBooksTable(controller);
        initSearchView(controller);
        initMenus(controller);

        userLabel = new Label();

        FlowPane bottomPane = new FlowPane();
        bottomPane.setHgap(10);
        bottomPane.setPadding(new Insets(10, 10, 10, 10));
        bottomPane.getChildren().addAll(searchModeBox, searchField, searchButton, userLabel);

        BorderPane mainPane = new BorderPane();
        mainPane.setCenter(booksTable);
        mainPane.setBottom(bottomPane);
        mainPane.setPadding(new Insets(10, 10, 10, 10));

        this.getChildren().addAll(menuBar, mainPane);
        VBox.setVgrow(mainPane, Priority.ALWAYS);

        showLoggedInUser(null);   // nobody is logged in at the start
    }

    private void initBooksTable(Controller controller) {
        booksTable = new TableView<>();
        booksTable.setEditable(false); // don't allow user updates (yet)
        booksTable.setPlaceholder(new Label("No rows to display"));

        // define columns
        TableColumn<Book, String> titleCol = new TableColumn<>("Title");
        TableColumn<Book, String> isbnCol = new TableColumn<>("ISBN");
        TableColumn<Book, LocalDate> publishedCol = new TableColumn<>("Published");
        TableColumn<Book, List<Author>> authorsCol = new TableColumn<>("Authors");
        TableColumn<Book, List<Genre>> genresCol = new TableColumn<>("Genres");
        TableColumn<Book, String> ratingCol = new TableColumn<>("My Rating");
        TableColumn<Book, User> addedByCol = new TableColumn<>("Added by");
        booksTable.getColumns().addAll(titleCol, isbnCol, publishedCol, authorsCol, genresCol, ratingCol, addedByCol);
        // give title column some extra space
        titleCol.prefWidthProperty().bind(booksTable.widthProperty().multiply(0.25));

        // define how to fill data for each cell,
        // get values from Book properties
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        isbnCol.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        publishedCol.setCellValueFactory(new PropertyValueFactory<>("published"));
        authorsCol.setCellValueFactory(new PropertyValueFactory<>("authors"));
        genresCol.setCellValueFactory(new PropertyValueFactory<>("genres"));
        ratingCol.setCellValueFactory(new PropertyValueFactory<>("myRatingText")); // my rating, empty if none
        addedByCol.setCellValueFactory(new PropertyValueFactory<>("addedBy"));     // empty if unknown

        // associate the table view with the data
        booksTable.setItems(booksInTable);

        // when the user selects a row, show details about the book.
        // The controller loads the reviews in a background thread and shows
        // the alert afterwards, so the alert never opens in the middle of the click.
        booksTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldBook, newBook) -> {
                    if (newBook != null) {
                        controller.onBookSelected(newBook);
                    }
                });
    }

    private void initSearchView(Controller controller) {
        searchField = new TextField();
        searchField.setPromptText("Search for...");
        searchModeBox = new ComboBox<>();
        searchModeBox.getItems().addAll(SearchMode.values());
        searchModeBox.setValue(SearchMode.Title);
        searchButton = new Button("Search");

        // event handling (dispatch to controller)
        EventHandler<ActionEvent> searchHandler =  (event) -> {
            String searchFor = searchField.getText();
            SearchMode mode = searchModeBox.getValue();
            controller.onSearchSelected(searchFor, mode);
        };
        searchButton.setOnAction(searchHandler);
        searchField.setOnAction(searchHandler);
    }

    private void initMenus(Controller controller) {

        Menu fileMenu = new Menu("File");
        loginItem = new MenuItem("Log in");
        loginItem.setOnAction(event -> showLoginDialog(controller));
        logoutItem = new MenuItem("Log out");
        logoutItem.setOnAction(event -> controller.onLogoutSelected());
        MenuItem connectItem = new MenuItem("Connect to Db");
        connectItem.setOnAction(event -> controller.onConnectSelected());
        MenuItem disconnectItem = new MenuItem("Disconnect");
        disconnectItem.setOnAction(event -> controller.onDisconnectSelected());
        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(event -> controller.onExitSelected());
        fileMenu.getItems().addAll(loginItem, logoutItem, new SeparatorMenuItem(),
                connectItem, disconnectItem, new SeparatorMenuItem(), exitItem);

        Menu searchMenu = new Menu("Search");
        MenuItem titleItem = new MenuItem("Title");
        MenuItem isbnItem = new MenuItem("ISBN");
        MenuItem authorItem = new MenuItem("Author");
        MenuItem genreItem = new MenuItem("Genre");
        MenuItem ratingItem = new MenuItem("My Rating");

        Menu manageMenu = new Menu("Manage");
        addItem = new MenuItem("Add book");
        addItem.setOnAction(event -> controller.onAddBookSelected());

        addAuthorItem = new MenuItem("Add author");
        addAuthorItem.setOnAction(event -> showAddAuthorDialog(controller));

        removeItem = new MenuItem("Remove selected book");
        removeItem.setOnAction(event -> showRemoveDialog(controller));

        rateItem = new MenuItem("Rate selected book");
        rateItem.setOnAction(event -> showRatingDialog(controller));

        reviewItem = new MenuItem("Review selected book");
        reviewItem.setOnAction(event -> showReviewDialog(controller));

        manageMenu.getItems().addAll(addItem, addAuthorItem, removeItem,
                new SeparatorMenuItem(), rateItem, reviewItem);

        menuBar = new MenuBar();
        menuBar.getMenus().addAll(fileMenu, searchMenu, manageMenu);

        titleItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Title));
        isbnItem.setOnAction(event -> searchModeBox.setValue(SearchMode.ISBN));
        authorItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Author));
        genreItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Genre));
        ratingItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Rating));

        searchMenu.getItems().addAll(titleItem, isbnItem, authorItem, genreItem, ratingItem);
    }

    private void showLoginDialog(Controller controller)
    {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Log in");

        TextField usernameField = new TextField();
        PasswordField passwordField = new PasswordField();   // shows dots instead of the password

        VBox content = new VBox(10);
        content.getChildren().addAll(
                new Label("Username"), usernameField,
                new Label("Password"), passwordField
        );
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
        {
            if (usernameField.getText().isBlank() || passwordField.getText().isEmpty())
            {
                showAlertAndWait("Enter username and password!", Alert.AlertType.WARNING);
                return;
            }
            controller.onLoginSelected(usernameField.getText().trim(), passwordField.getText());
        }
    }

    /**
     * Shows the "Add book" dialog.
     * @param authors all authors to choose from (loaded by the controller)
     * @param genres  all genres to choose from (loaded by the controller)
     * @return the new book, or null if the user pressed Cancel or didn't fill in everything
     */
    public Book showAddBookDialog(List<Author> authors, List<Genre> genres)
    {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Book");

        TextField titleField = new TextField();
        TextField isbnField = new TextField();
        DatePicker publishedField = new DatePicker();

        // a book can have many authors and genres, so the user can select several (Ctrl + click)
        ListView<Author> authorList = new ListView<>();
        authorList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        authorList.getItems().addAll(authors); // only already known authors, new ones via Manage > Add author
        authorList.setPrefHeight(120);

        ListView<Genre> genreList = new ListView<>();
        genreList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        genreList.getItems().addAll(genres);
        genreList.setPrefHeight(120);

        VBox content = new VBox(10);

        content.getChildren().addAll(
                new Label("Title"), titleField,
                new Label("ISBN"), isbnField,
                new Label("Published"), publishedField,
                new Label("Authors (Ctrl + click to select several)"), authorList,
                new Label("Genres (Ctrl + click to select several)"), genreList
        );

        dialog.getDialogPane().setContent(content);

        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK, ButtonType.CANCEL
        );

        if (dialog.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK)
        {
            return null;
        }

        if (titleField.getText().isBlank() || isbnField.getText().isBlank()
                || publishedField.getValue() == null
                || authorList.getSelectionModel().getSelectedItems().isEmpty()
                || genreList.getSelectionModel().getSelectedItems().isEmpty())
        {
            showAlertAndWait("Fill in all fields!", Alert.AlertType.WARNING);
            return null;
        }

        Book book = new Book(
                isbnField.getText(),
                titleField.getText(),
                publishedField.getValue()
        );

        for (Author author : authorList.getSelectionModel().getSelectedItems())
        { book.addAuthor(author); }

        for (Genre genre : genreList.getSelectionModel().getSelectedItems())
        { book.addGenre(genre); }

        return book;
    }

    private void showAddAuthorDialog(Controller controller)
    {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Author");

        TextField nameField = new TextField();
        DatePicker bornField = new DatePicker();

        VBox content = new VBox(10);
        content.getChildren().addAll(
                new Label("Name"), nameField,
                new Label("Born"), bornField
        );
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
        {
            if (nameField.getText().isBlank() || bornField.getValue() == null)
            {
                showAlertAndWait("Fill in all fields!", Alert.AlertType.WARNING);
                return;
            }
            controller.onAddAuthorSelected(new Author(nameField.getText().trim(), bornField.getValue()));
        }
    }

    /**
     * @return the book that is selected in the table, or null (then a warning is shown)
     */
    private Book getSelectedBook()
    {
        Book book = booksTable.getSelectionModel().getSelectedItem();
        if (book == null)
        {
            showAlertAndWait("Search and select a book in the table first!", Alert.AlertType.WARNING);
        }
        return book;
    }

    private void showRemoveDialog(Controller controller)
    {
        Book book = getSelectedBook();
        if (book == null)
        {
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + book.getTitle() + "\"?\nIts ratings and reviews are deleted too.");
        alert.setTitle("Remove book");

        if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
        {
            controller.onRemoveBookSelected(book);
        }
    }

    private void showRatingDialog(Controller controller)
    {
        Book book = getSelectedBook();
        if (book == null)
        {
            return;
        }

        ChoiceDialog<Integer> dialog = new ChoiceDialog<>(5, 1, 2, 3, 4, 5);
        dialog.setTitle("Rate book");
        dialog.setHeaderText("Rate \"" + book.getTitle() + "\"");
        dialog.setContentText("Rating (1-5):");

        Integer rating = dialog.showAndWait().orElse(null);
        if (rating != null)
        {
            controller.onRateBookSelected(book, rating);
        }
    }

    private void showReviewDialog(Controller controller)
    {
        Book book = getSelectedBook();
        if (book == null)
        {
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Review book");
        dialog.setHeaderText("Your review of \"" + book.getTitle() + "\"");

        TextArea textArea = new TextArea();
        textArea.setWrapText(true);
        textArea.setPrefRowCount(6);
        dialog.getDialogPane().setContent(textArea);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
        {
            controller.onReviewBookSelected(book, textArea.getText().trim());
        }
    }

}
