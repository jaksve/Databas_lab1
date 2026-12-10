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
import java.sql.SQLException;

public class Main extends Application {
    @Override
    public void start(Stage primaryStage) throws IOException {
        //IBooksDb booksDb = new BooksDbMockImpl(); // model
        IBooksDb booksDb = new BooksDbPostgreSQLImpl(); // model
        BooksView booksView = new BooksView(booksDb); // also creates a controller
        // Don't forget to connect to the db, somewhere...

        Scene scene = new Scene(booksView, 800, 600);
        primaryStage.setTitle("Books Database Client");
        // add an exit handler to the stage (X)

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