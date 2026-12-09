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
import java.time.LocalDate;

import java.sql.Date;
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

    private MenuBar menuBar;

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
     * Notify user on input error or exceptions.
     *
     * @param msg  the message
     * @param type types: INFORMATION, WARNING et c.
     */
    protected void showAlertAndWait(String msg, Alert.AlertType type) {
        // types: INFORMATION, WARNING et c.
        Alert alert = new Alert(type, msg);
        alert.showAndWait();
    }

    void init(Controller controller) {

        booksInTable = FXCollections.observableArrayList();

        // init views and event handlers
        initBooksTable();
        initSearchView(controller);
        initMenus(controller);

        FlowPane bottomPane = new FlowPane();
        bottomPane.setHgap(10);
        bottomPane.setPadding(new Insets(10, 10, 10, 10));
        bottomPane.getChildren().addAll(searchModeBox, searchField, searchButton);

        BorderPane mainPane = new BorderPane();
        mainPane.setCenter(booksTable);
        mainPane.setBottom(bottomPane);
        mainPane.setPadding(new Insets(10, 10, 10, 10));

        this.getChildren().addAll(menuBar, mainPane);
        VBox.setVgrow(mainPane, Priority.ALWAYS);
    }

    private void initBooksTable() {
        booksTable = new TableView<>();
        booksTable.setEditable(false); // don't allow user updates (yet)
        booksTable.setPlaceholder(new Label("No rows to display"));

        // define columns
        TableColumn<Book, String> titleCol = new TableColumn<>("Title");
        TableColumn<Book, String> isbnCol = new TableColumn<>("ISBN");
        TableColumn<Book, Date> publishedCol = new TableColumn<>("Published");
        booksTable.getColumns().addAll(titleCol, isbnCol, publishedCol);
        // give title column some extra space
        titleCol.prefWidthProperty().bind(booksTable.widthProperty().multiply(0.5));

        // define how to fill data for each cell, 
        // get values from Book properties
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        isbnCol.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        publishedCol.setCellValueFactory(new PropertyValueFactory<>("published"));

        // associate the table view with the data
        booksTable.setItems(booksInTable);

        // an example on how to detect which row the user selects
        booksTable.getSelectionModel()
                .selectedIndexProperty()
                .addListener((obs, oldIndex, newIndex) -> {
                    System.out.println("Selected row: " + newIndex.intValue());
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
        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(event -> controller.onExitSelected());
        MenuItem connectItem = new MenuItem("Connect to Db");
        connectItem.setOnAction(event -> controller.onConnectSelected());
        MenuItem disconnectItem = new MenuItem("Disconnect");
        disconnectItem.setOnAction(event -> controller.onDisconnectSelected());
        fileMenu.getItems().addAll(exitItem, connectItem, disconnectItem);

        Menu searchMenu = new Menu("Search");
        MenuItem titleItem = new MenuItem("Title");
        MenuItem isbnItem = new MenuItem("ISBN");
        MenuItem authorItem = new MenuItem("Author");
        MenuItem genreItem = new MenuItem("Genre");
        MenuItem ratingItem = new MenuItem("Rating");

        Menu manageMenu = new Menu("Manage");
        MenuItem addItem = new MenuItem("Add");
        addItem.setOnAction(event -> showAddBookDialog(controller));

        MenuItem removeItem = new MenuItem("Remove");
        MenuItem updateItem = new MenuItem("Update");
        manageMenu.getItems().addAll(addItem, removeItem, updateItem);

        menuBar = new MenuBar();
        menuBar.getMenus().addAll(fileMenu, searchMenu, manageMenu);

        titleItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Title));
        isbnItem.setOnAction(event -> searchModeBox.setValue(SearchMode.ISBN));
        authorItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Author));
        genreItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Genre));
        ratingItem.setOnAction(event -> searchModeBox.setValue(SearchMode.Rating));

        searchMenu.getItems().addAll(titleItem, isbnItem, authorItem, genreItem, ratingItem);

        // TODO: add event handlers ...
    }

    private void showAddBookDialog(Controller controller)
    {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Book");

        TextField titleField = new TextField();
        TextField isbnField = new TextField();
        DatePicker publishedField = new DatePicker();

        ComboBox<Author> authorBox = new ComboBox<>();
        ComboBox<Genre> genreBox = new ComboBox<>();

        // Temporary test data
        authorBox.getItems().addAll(
                new Author("Geordie Greep", LocalDate.of(1970, 2, 3)),
                new Author("Karl Ove Knausgård", LocalDate.of(1969, 12, 6)) );

        genreBox.getItems().addAll(
                new Genre("Poetry"),
                new Genre("Cooking"),
                new Genre("Dungeon Novel")
        );

        VBox content = new VBox(10);

        content.getChildren().addAll(
                new Label("Title"), titleField,
                new Label("ISBN"), isbnField,
                new Label("Published"), publishedField,
                new Label("Author"), authorBox,
                new Label("Genre"), genreBox
        );

        dialog.getDialogPane().setContent(content);

        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK, ButtonType.CANCEL
        );

        if (dialog.showAndWait().orElse(ButtonType.CANCEL)
                == ButtonType.OK)
        {
            if (titleField.getText().isBlank() || isbnField.getText().isBlank()
                    || publishedField.getValue() == null
                    || authorBox.getValue() == null
                    || genreBox.getValue() == null)
            {
                showAlertAndWait("Fill in all fields!", Alert.AlertType.WARNING);
                return;
            }

            Book book = new Book(
                    isbnField.getText(),
                    titleField.getText(),
                    publishedField.getValue()
            );

            book.addAuthor(authorBox.getValue());
            book.addGenre(genreBox.getValue());

            controller.onAddBookSelected(book);
        }
    }

}
