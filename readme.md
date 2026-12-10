# Books Database Client (HI1030, Lab 1)

This is our JavaFX program for a small library database in PostgreSQL. We started with Anders Lindström's Books-Mock-Implementation and use JDBC to connect to the database.

We have done both the G part and the VG part: login, several users, reviews, deleting books, and all database calls run in a separate thread.

Everyone can search for books without logging in. You can search by title, ISBN, author, genre or My Rating. Choose what you want to search for in the search box or the Search menu, type something and press Enter or Search. You don't need to type the whole name or use the correct upper/lower case.

To do anything else you have to log in with File > Log in. At the bottom of the window you can see who is logged in. When nobody is logged in, the menu items for adding, removing, rating and reviewing are disabled.

When you are logged in you can:

- add a book with Manage > Add book. You can choose several authors and genres with Ctrl + click. Only authors that already exist can be chosen, so if the author is new you first add it with Manage > Add author.
- remove the selected book with Manage > Remove selected book. You have to confirm first. Its ratings and reviews are removed too, but the authors and genres stay.
- rate the selected book (1-5) with Manage > Rate selected book. Each user can only have one rating per book, so if you rate the same book again it replaces your old rating.
- review the selected book with Manage > Review selected book. A review has a text and the date it was written.

The table shows title, ISBN, publish date, authors, genres, My Rating and Added by. My Rating is your own rating of the book, and it is empty if you haven't rated it or aren't logged in. Searching by My Rating also only looks at your own ratings, so you have to be logged in for that. Added by shows who added the book. It is empty for books that were added before we had login.

If you click a book you get the details: who added the book, the name, birth date, ID and "added by" of each author, and all reviews with date and writer. If nothing matches a search, we clear the table and show a message. After logging in, logging out or rating, we run the last search again so the table is up to date.

## How to run it

You need JDK 24 or newer and PostgreSQL running on localhost:5432. The JDBC driver is already in pom.xml and we have the Maven wrapper in the project.

1. Run create_library.sql as postgres to create library_db.
2. Connect to library_db and run create_library_tables.sql, populate_library_tables.sql and create_user.sql in that order. Change the password in create_user.sql first.
3. Set these environment variables in IntelliJ (Run > Edit Configurations > Environment variables):

   BOOKSDB_USER=BOOKSDB_USER

   BOOKSDB_PASSWORD=<the password from create_user.sql>

4. Run Main.java in IntelliJ. You can also use `./mvnw javafx:run` or `mvnw.cmd javafx:run` on Windows.

If you already have a database from the G part, you don't have to start over. Just run upgrade_to_vg.sql once as postgres. It adds the new columns, the review table and the new permissions, and gives the old users a username and password. It doesn't remove any data.

The test users are:

| Username | Password  | Name              |
|----------|-----------|-------------------|
| hooba    | hooba123  | Hooba Stankgård   |
| eminem   | eminem123 | Eminem Rappareson |
| kjell    | kjell123  | Kjell Attack      |
| guest    | guest123  | Guest             |

There is no "register" function in the program, so new users are added with SQL (as postgres):

```
INSERT INTO library.T_User(name, dob, username, password_hash)
VALUES ('New Person', DATE '2000-01-01', 'newuser', public.crypt('secret', public.gen_salt('bf')));
```

There is a .env.example that you can copy to .env to keep your login information locally. Java doesn't read .env automatically, so you still need to set the environment variables. .env is in .gitignore. If BOOKSDB_USER is missing, the program tries postgres.

The program connects to the database when you do the first search, or you can connect manually from File > Connect to Db.

## Database

All SQL files and the ER diagram (Erd_Diagram.png) are in sql/. The diagram shows Book, Author, Genre and User from the G part, but not the tables for the M:N relations, the rating attribute or the VG additions. This is our relational model:

```
T_User        (uno PK, name, dob, username UNIQUE, password_hash)
T_Book        (bno PK, title, publish_date, isbn, added_by FK -> T_User)
T_Author      (ano PK, name, dob, added_by FK -> T_User)
T_Genre       (gno PK, genre_name)

T_Book_Author (bno FK -> T_Book, ano FK -> T_Author,  PK = (bno, ano))
T_Book_Genre  (bno FK -> T_Book, gno FK -> T_Genre,   PK = (bno, gno))
T_User_Rating (bno FK -> T_Book, uno FK -> T_User, rating,  PK = (bno, uno))
T_Review      (rno PK, bno FK -> T_Book, uno FK -> T_User, review_text, review_date)
```

A book can have several authors and genres, so we need T_Book_Author and T_Book_Genre. Same thing with T_User_Rating, but here the relation also has an attribute rating. Since (bno, uno) is the Primary Key, each user can only have one rating per book. We also have a CHECK for rating between 1 and 5.

T_Review is its own table with its own key rno, because a user can write several reviews of the same book. review_date gets today's date from PostgreSQL (CURRENT_DATE).

added_by in T_Book and T_Author is a Foreign Key to the user who added the row. It can be NULL, which means the book or author was added before we had login.

We never store the users' passwords. password_hash is made with crypt() from the PostgreSQL extension pgcrypto, with a random salt (gen_salt('bf')). At login we let the database compare: crypt(typed password, stored hash) only gives the stored hash back if the password is right.

IDs like bno and ano are GENERATED BY DEFAULT AS IDENTITY, so PostgreSQL generates them for us. ISBN is not unique in our database, so we use bno to identify a book.

All tables are in the schema library. We use BOOKSDB_USER to connect from Java. It only gets the rights the program needs:

- SELECT and INSERT on T_Book, T_Author, T_Genre and the relation tables, to search and add
- DELETE on T_Book, T_Book_Author, T_Book_Genre, T_User_Rating and T_Review, to remove a book with everything that belongs to it
- UPDATE on T_User_Rating, to change your rating
- SELECT and INSERT on T_Review
- only SELECT on T_User, to check the login. The program can't change users.

The first three SQL scripts create the database, tables and test data. create_user.sql creates BOOKSDB_USER and sets its permissions. upgrade_to_vg.sql upgrades a database from the G part (see above). There are also some SELECT examples in library_queries.sql. If you want to start over, drop_library.sql removes the whole library schema including all the data.

## How we did it

All Java classes are under src/main/java/se/kth/anderslm/booksdb/. We kept the MVC structure from the template.

Main creates the model and BooksView, and BooksView creates the Controller. BooksView handles the GUI (table, search box, menus, Dialog and Alert), while Controller calls the methods in IBooksDb and tells the view what to show. So the Controller doesn't need to know if we use a real database or fake data. If we just want to test the GUI, we can change BooksDbPostgreSQLImpl to BooksDbMockImpl in Main.

The model contains Book, Author, Genre, User and Review. A Book has a list of Author and a list of Genre, since it can have several of both. Book and Author also have the User who added them, and a Review has the User who wrote it. User doesn't contain the password, only the id, username and name.

In BooksDbPostgreSQLImpl, connect() uses DriverManager.getConnection(url, user, password). We keep the same Connection until disconnect(). We also close it when the user clicks X or File > Exit. In Main we use setOnCloseRequest for X.

For SQL we use PreparedStatement with ? parameters, so we don't put the user's input directly into SQL. This helps avoid SQL injection. We use try-with-resources for PreparedStatement and ResultSet so they are closed even if something goes wrong. If we get a SQLException, the model throws ConnectionException, SelectException, InsertException or DeleteException depending on what we were doing. The Controller works with Java objects and these exceptions, so we don't need JDBC code there.

### Threads

Every select, insert, update, delete and transaction runs in a separate thread, so the window doesn't freeze while we wait for the database. We do this in the Controller, like this:

```
new Thread(() -> {
    List<Book> result = booksDb.findBooksByTitle(...);       // in the background thread
    Platform.runLater(() -> booksView.displayBooks(result));  // back on the JavaFX thread
}).start();
```

JavaFX only lets us change the window from its own thread (the JavaFX Application Thread). That's why we use Platform.runLater to show the result or an alert when the background thread is done.

Since several threads can use the model at the same time, all public methods in BooksDbPostgreSQLImpl are synchronized. Then only one thread at a time uses the Connection. Otherwise, for example, a search could end up inside the transaction of another thread's addBook.

The Add book dialog needs all authors and genres. So the Controller first loads them in a background thread, then shows the dialog on the JavaFX thread, and then saves the book in another background thread.

The only database call that doesn't run in a thread is disconnect() when the program closes, because we want to be sure the connection is closed before the program ends.

### Login

The model remembers who is logged in (currentUser). login() checks the username and password with the SQL above and returns a User, or null if they are wrong. Everything you add is saved with your uno: added_by for books and authors, uno for ratings and reviews. If nobody is logged in, these methods throw an exception, so the model checks this too, not only the menus.

The Controller also keeps the logged in User, so it can show the name and enable or disable the menu items in the View.

### Searching

Searching was a bit tricky because a book can have several authors and genres. We use one SELECT for each search, with LEFT JOIN between T_Book, T_Book_Author, T_Author, T_Book_Genre and T_Genre. If we used INNER JOIN, a book without authors or genres would disappear from the result.

We also join T_User twice: once for the user who added the book and once for the user who added the author. Since it's the same table twice, they need different names (ub and ua). And we join the rating of the logged in user:

```
LEFT JOIN T_User_Rating r ON r.bno = b.bno AND r.uno = ?
```

Since (bno, uno) is the Primary Key there is at most one such row per book, so this doesn't give us more rows. If nobody is logged in we use -1 as uno, so r.rating is always NULL.

This SELECT ... FROM ... JOIN part is the same for all five searches, so we have written it once (SELECT_BOOKS) and each search method adds its own WHERE.

When searching by author or genre we use WHERE b.bno IN (subquery). For example, if a book has three authors and we search for one of them, we still want to show all three in the table. The subquery finds the matching bno and the outer SELECT gets the rest of the information. Searching by My Rating just uses WHERE r.rating = ?. All filtering is done in PostgreSQL.

But if a book has three authors and two genres, the JOIN still gives us six rows for the same book. We use mapBooks(ResultSet rs) in all five search methods to solve this. We look at bno and create a Book only if we haven't already created it. We also read My Rating and Added by when creating it. Then we add the Author and Genre to that Book. addAuthor and addGenre check equals (using the database ID), so the same Author or Genre isn't added several times. If there is NULL in the author or genre columns, we just skip it.

The reviews are not part of this big SELECT. They are only loaded (findReviewsByBook) when you click a book, since you don't need them in the table.

### Transactions

Adding a book also needs several SQL operations. We first INSERT into T_Book, then add the links in T_Book_Author and T_Book_Genre (and create new author or genre rows if needed). What if the book is inserted but something goes wrong when adding the authors? We would have half the data saved.

So in addBook we set autoCommit to false, insert the book and get its bno using RETURN_GENERATED_KEYS. Then addAuthorsToBook and addGenresToBook use the same Connection and don't commit by themselves. If everything works we call commit(), otherwise rollback(). We catch exceptions including other exceptions than SQLException, for example NullPointerException. In finally we set autoCommit back to true.

deleteBook works the same way. T_Book_Author, T_Book_Genre, T_User_Rating and T_Review point to the book with Foreign Keys, so PostgreSQL doesn't let us delete the book first. We delete from those tables first and from T_Book last, all in one transaction. If the book doesn't exist, or something fails, we roll back and nothing is deleted.

addRating is simpler, since it's just one INSERT with ON CONFLICT (bno, uno) DO UPDATE. If you have already rated the book, we just update your old rating. addAuthor and addReview are also just one INSERT each.

## Testing

With the original test data from populate_library_tables.sql, you can try these searches without logging in:

- Title: mackor (2 books)
- ISBN: 10015 (the PostgreSQL book, 2 authors, 2 genres)
- Author: greta (2 books, the group work book should still show all 3 authors)
- Genre: existential (4 books)
- My Rating: should say that you have to log in first
- finns-inte (empty table and "No results found.")
- tonfisk (the book "Mitt liv som en oöppnad burk tonfisk" has no authors or genres on purpose; clicking it should show "No authors registered")

Check that Add book, Add author, Remove, Rate and Review are disabled. Then log in with a wrong password (you should get "Wrong username or password.") and then as hooba / hooba123. Now:

- search Title: PostgreSQL. My Rating should show 5 (Hooba's rating).
- My Rating: 5 should give the 2 books Hooba rated 5. Books that only other users rated 5 should not show up.
- add an author with Manage > Add author, then add a book with that author. The Added by column should show Hooba Stankgård, and clicking the book should show Hooba as the one who added both the book and the author.
- write a review of the book, search again and click it. The review should show with today's date and Hooba's name.
- rate the book 4. My Rating should show 4. Log out and log in as eminem / eminem123: My Rating should be empty, because it's Hooba's rating. Rate it 2 as Eminem; now there are two ratings for the book in T_User_Rating, one per user.
- remove the book. It should disappear from the table, and its ratings and reviews should be gone from the database too.

When you close the window with X, there should be no BOOKSDB_USER session left in pg_stat_activity.

To test rollback, you can temporarily remove the INSERT permission from BOOKSDB_USER (run as postgres):

```
REVOKE INSERT ON library.T_Book_Author FROM "BOOKSDB_USER";
```

Now try adding a book. Inserting into T_Book works, but adding the authors fails. You should get an error, and the book should not exist in T_Book either. Give the permission back when you're done:

```
GRANT INSERT ON library.T_Book_Author TO "BOOKSDB_USER";
```
