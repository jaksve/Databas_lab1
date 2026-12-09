package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;

import org.example.data.Book;
import org.example.data.BooksDb;
import org.example.data.DatabaseHandler;

import static java.lang.System.in;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) throws SQLException {

//Init the databaseHandler:
        String user = "postgres"; // username (or use hardcoded values)
        String pwd = "berlin44"; // password
        System.out.println(user + ", *********");
        String database = "library_db"; // the name of the specific database
        String serverUrl = "jdbc:postgresql://localhost:5432/" + database
                + "?UseClientEnc=UTF8";
        //DatabaseHandler dbHandler = new DatabaseHandler(user,pwd,serverUrl);
        //dbHandler.connect(user,pwd,serverUrl);

            // execute a query
            //dbHandler.executeQuery( "SELECT * FROM library.T_book");

            BooksDb db = new BooksDb();
            try {
                db.connect();
                List<Book> bookList = db.findBooksByTitle("29");
                for ( Book b : bookList)
                {
                    System.out.println(b.toString());
                }
                List<Book> bookList2 = db.findBooksByIsbn("958-0-306-40615-7");
                System.out.println("booklist2: ");
                for ( Book b : bookList2)
                {
                    System.out.println(b.toString());
                }
                Book.Genre GenreRap = new Book.Genre("Freestyle Rap");
                Book.Author knausGard = new Book.Author("Karl Ove Knausgård",LocalDate.parse("1969-12-06"));
                Book newBook = new Book("958-0-306-40615-2","Ät dig smal med grus", LocalDate.now());

                newBook.addGenre(GenreRap);
                newBook.addAuthor(knausGard);
                int id =db.addBook(newBook);
                List<Book> bookList3 = db.findBooksByIsbn(newBook.getIsbn());
                System.out.println("booklist3: ");
                for ( Book b : bookList3)
                {
                    System.out.println(b.toString());
                }
            }catch (Exception e)
            { System.err.println("error connecting" +e);}

            //

    }
}