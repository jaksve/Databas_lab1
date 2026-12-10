package se.kth.anderslm.booksdb;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import se.kth.anderslm.booksdb.model.BooksDbPostgreSQLImpl;
import se.kth.anderslm.booksdb.model.IBooksDb;
import se.kth.anderslm.booksdb.model.BooksDbMockImpl;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.view.BooksView;

import java.io.IOException;

public class Main extends Application {
    @Override
    public void start(Stage primaryStage) throws IOException {
        //IBooksDb booksDb = new BooksDbMockImpl(); // model with fake data, for testing the GUI
        IBooksDb booksDb = new BooksDbPostgreSQLImpl(); // model
        BooksView booksView = new BooksView(booksDb); // also creates a controller
        // the model connects automatically on the first query (or via File > Connect to Db)

        Scene scene = new Scene(booksView, 800, 600);
        primaryStage.setTitle("Books Database Client");
        // when the user closes the window with [X], close the database connection

        primaryStage.setOnCloseRequest(event ->
        {
            try
            { booksDb.disconnect();}

            catch (ConnectionException e)
            { System.err.println(e.getMessage());}


        }


        );
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}