package se.kth.anderslm.booksdb.model;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.DeleteException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of IBooksDb for a PostgreSQL database, using JDBC.
 * <p>
 * All searching and filtering is done by the database (in the WHERE part of the SQL),
 * so we never load the whole database into Java.
 * <p>
 * We always use PreparedStatement with ? parameters. The value the user typed is sent
 * separately from the SQL text, so it can not change the SQL (no SQL injection), and we
 * don't have to think about quotes in the input.
 * <p>
 * Every PreparedStatement and ResultSet is opened in a try-with-resources block, so it is
 * closed automatically when the block ends, also when an exception is thrown.
 * <p>
 * Threads: the controller calls these methods from background threads. All public
 * methods are <b>synchronized</b>, so only one thread at a time can use the connection.
 * Otherwise two threads could, for example, mix their statements into the same
 * transaction in addBook.
 */
public class BooksDbPostgreSQLImpl implements IBooksDb
{
    private String database = "library_db";
    private String serverURL = "jdbc:postgresql://localhost:5432/" + database + "?UseClientEnc=UTF8";
    // credentials are read from environment variables, never commit real passwords
    private String username = System.getenv().getOrDefault("BOOKSDB_USER", "postgres");
    private String password = System.getenv("BOOKSDB_PASSWORD");

    private Connection connection = null;

    private User currentUser = null;   // the user who is logged in, null if nobody

    /*
     * How the five search methods work:
     *
     * Each query joins T_Book with its authors and genres, so we get everything we need
     * for the table in ONE query:
     *   T_Book -> T_Book_Author -> T_Author   and   T_Book -> T_Book_Genre -> T_Genre
     *
     * We use LEFT JOIN, so a book without authors or genres is still returned
     * (the author and genre columns are then NULL).
     *
     * We also join in:
     * - "my" rating of the book: the rating of the user who is logged in (the first ?).
     *   The primary key of T_User_Rating is (bno, uno), so there is at most ONE such
     *   row per book, and the join doesn't give us more rows. NULL if I haven't rated it.
     * - the user who added the book (ub) and the user who added the author (ua).
     *   T_User is joined twice, so it needs two different names.
     *
     * This part is the same for all five searches, so it is written once here.
     * Each search method adds its own WHERE part.
     *
     * For author and genre we use "b.bno IN (subquery)". That way we first find WHICH
     * books match, and then still get ALL authors and genres of those books, not only
     * the one that matched. The rating search just uses my rating (r.rating).
     *
     * The rows from the query are turned into Book objects by mapBooks().
     */
    private static final String SELECT_BOOKS = """
    SELECT b.bno, b.isbn, b.title, b.publish_date,
           a.ano, a.name AS author_name, a.dob,
           g.gno, g.genre_name,
           r.rating AS my_rating,
           ub.uno AS book_user_id,   ub.username AS book_username,   ub.name AS book_user_name,
           ua.uno AS author_user_id, ua.username AS author_username, ua.name AS author_user_name
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a       ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg  ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g        ON g.gno = bg.gno
    LEFT JOIN library.T_User_Rating r  ON r.bno = b.bno AND r.uno = ?
    LEFT JOIN library.T_User ub        ON ub.uno = b.added_by
    LEFT JOIN library.T_User ua        ON ua.uno = a.added_by
    """;

    /**
     * Opens a connection to the database, if we don't already have an open one.
     * @throws ConnectionException if the server can't be reached or the login is wrong
     */
    @Override
    public synchronized void connect() throws ConnectionException
    {
        try
        {
            if (connection == null || connection.isClosed())
             {
                 connection = DriverManager.getConnection(serverURL,username,password);
             }
        }

        catch (SQLException e)
        {
            throw new ConnectionException("Can't connect to server.", e); }

    }

    /**
     * Closes the connection. Safe to call even if we are not connected.
     */
    @Override
    public synchronized void disconnect() throws ConnectionException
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

    /**
     * Checks the username and password. The password is never stored in the program.
     * T_User only has a hash of the password, made with crypt() from the pgcrypto
     * extension. crypt(typed password, stored hash) gives the same hash again only
     * if the typed password is right, so we let the database compare them.
     *
     * @param username the username
     * @param password the password the user typed
     * @return the user, or null if the username or password is wrong
     */
    @Override
    public synchronized User login(String username, String password) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT uno, username, name
    FROM library.T_User
    WHERE username = ? AND password_hash = public.crypt(?, password_hash)
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    currentUser = new User(rs.getInt("uno"), rs.getString("username"), rs.getString("name"));
                    return currentUser;
                }
                return null;   // wrong username or password
            }
        } catch (SQLException e) {
            throw new SelectException("login failed for: " + username, e);
        }
    }

    /**
     * Forgets the user who is logged in. No database call is needed.
     */
    @Override
    public synchronized void logout() {
        currentUser = null;
    }

    /**
     * Rates a book, as the user who is logged in.
     * T_User_Rating has the primary key (bno, uno), so a user can only have one
     * rating per book. If the user has already rated the book, ON CONFLICT replaces
     * the old rating instead of failing.
     * This is a single statement, so no explicit transaction is needed.
     *
     * @param rating the rating, 1-5 (the database has a CHECK for this)
     * @param book   the book to rate, only its id is used
     * @throws InsertException if nobody is logged in, or the insert fails,
     *                         for example if the rating is not 1-5
     */
    @Override
    public synchronized void addRating(int rating, Book book) throws InsertException{
        if (currentUser == null) {
            throw new InsertException("You must be logged in to rate a book.");
        }
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = """
    INSERT INTO library.t_user_rating (bno, uno, rating)
    VALUES (?, ?, ?)
    ON CONFLICT (bno, uno) DO UPDATE SET rating = EXCLUDED.rating
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, book.getBookId());
            ps.setInt(2, currentUser.getUserId());
            ps.setInt(3, rating);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new InsertException("addRating failed for: " + book.getTitle(), e);
        }
    }

    /**
     * Finds books whose title contains the given text (not case sensitive).
     * @param title the text to search for
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public synchronized List<Book> findBooksByTitle(String title) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
           throw new SelectException("error connecting to database: ",e);
        }

        String sql = SELECT_BOOKS + """
    WHERE b.title ILIKE ? ESCAPE '\\'
    ORDER BY b.bno
    """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, currentUserId());                     // for "my rating"
            ps.setString(2, "%" + escapeLike(title) + "%");   // substring match

            try (ResultSet rs = ps.executeQuery()) {
                return mapBooks(rs);
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByTitle failed for: " + title, e);
        }
    }

    /**
     * Finds books whose ISBN contains the given text.
     * @param isbn the text to search for, for example a part of an ISBN
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public synchronized List<Book> findBooksByIsbn(String isbn) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = SELECT_BOOKS + """
    WHERE b.isbn ILIKE ? ESCAPE '\\'
    ORDER BY b.bno
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, currentUserId());                    // for "my rating"
            ps.setString(2, "%" + escapeLike(isbn) + "%");   // substring match

            try (ResultSet rs = ps.executeQuery()) {
                return mapBooks(rs);
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByIsbn failed for: " + isbn, e);
        }
    }

    /**
     * Finds books that have at least one author whose name contains the given text.
     * All authors of a matching book are returned, not only the one that matched.
     * @param authorName the text to search for in the author names
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public synchronized List<Book> findBooksByAuthor(String authorName) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = SELECT_BOOKS + """
    WHERE b.bno IN (
        SELECT ba2.bno
        FROM library.T_Book_Author ba2
        JOIN library.T_Author a2 ON a2.ano = ba2.ano
        WHERE a2.name ILIKE ? ESCAPE '\\'
    )
    ORDER BY b.bno
    """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, currentUserId());                          // for "my rating"
            ps.setString(2, "%" + escapeLike(authorName) + "%");   // substring match

            try (ResultSet rs = ps.executeQuery()) {
                return mapBooks(rs);
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByAuthor failed for: " + authorName, e);
        }
    }

    /**
     * Finds books that have at least one genre whose name contains the given text.
     * All genres of a matching book are returned, not only the one that matched.
     * @param genreName the text to search for in the genre names
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public synchronized List<Book> findBooksByGenre(String genreName) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = SELECT_BOOKS + """
    WHERE b.bno IN (
        SELECT bg2.bno
        FROM library.T_Book_Genre bg2
        JOIN library.T_Genre g2 ON g2.gno = bg2.gno
        WHERE g2.genre_name ILIKE ? ESCAPE '\\'
    )
    ORDER BY b.bno
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, currentUserId());                         // for "my rating"
            ps.setString(2, "%" + escapeLike(genreName) + "%");   // substring match

            try (ResultSet rs = ps.executeQuery()) {
                return mapBooks(rs);
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByGenre failed for: " + genreName, e);
        }
    }

    /**
     * Finds books that I (the user who is logged in) have given exactly this rating.
     * Ratings from other users are not searched. If nobody is logged in, the
     * result is always empty.
     * @param rate the rating to search for (1-5)
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public synchronized List<Book> findBooksByRating(int rate) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = SELECT_BOOKS + """
    WHERE r.rating = ?
    ORDER BY b.bno
    """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, currentUserId());   // r = my rating
            ps.setInt(2, rate);

            try (ResultSet rs = ps.executeQuery()) {
                return mapBooks(rs);
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByRating failed for: " + rate, e);
        }
    }

    /**
     * Turns the rows from a search query into a list of Book objects.
     * <p>
     * Because of the JOINs, the same book can come back on many rows: one row for
     * every (author, genre) combination. A book with 2 authors and 3 genres gives 6 rows.
     * So for each row we:
     * <ol>
     *   <li>look for a Book with the same bno (primary key) that we already created,
     *       and create a new Book only if there is none. We use bno and not ISBN,
     *       because two different books could have the same ISBN in our table.
     *       A new book also gets my rating and the user who added it.</li>
     *   <li>add the author and genre on the row to that book. Book.addAuthor and
     *       Book.addGenre skip an author/genre the book already has, so the
     *       repeated values on the other rows are not added twice.</li>
     * </ol>
     * If the author or genre on a row is NULL (the book has none, LEFT JOIN), nothing
     * is added, so the book just gets an empty list.
     *
     * @param rs the result of a search query made with SELECT_BOOKS
     * @return one Book per bno, in the same order as in the result
     */
    private List<Book> mapBooks(ResultSet rs) throws SQLException {
        List<Book> books = new ArrayList<>();

        while (rs.next()) {
            int bno = rs.getInt("bno");

            Book book = null;
            for (Book b : books) {
                if (b.getBookId() == bno) {
                    book = b;
                }
            }
            if (book == null) {
                book = new Book(bno, rs.getString("isbn"), rs.getString("title"),
                        rs.getObject("publish_date", LocalDate.class));
                // getInt gives 0 if the value is NULL (I haven't rated the book)
                book.setMyRating(rs.getInt("my_rating"));

                int bookUserId = rs.getInt("book_user_id");   // 0 if NULL (unknown)
                if (bookUserId > 0) {
                    book.setAddedBy(new User(bookUserId, rs.getString("book_username"),
                            rs.getString("book_user_name")));
                }
                books.add(book);
            }

            String authorName = rs.getString("author_name");
            if (authorName != null) {
                Author author = new Author(rs.getInt("ano"), authorName,
                        rs.getObject("dob", LocalDate.class));

                int authorUserId = rs.getInt("author_user_id");   // 0 if NULL (unknown)
                if (authorUserId > 0) {
                    author.setAddedBy(new User(authorUserId, rs.getString("author_username"),
                            rs.getString("author_user_name")));
                }
                book.addAuthor(author);
            }

            String genreName = rs.getString("genre_name");
            if (genreName != null) {
                book.addGenre(new Genre(rs.getInt("gno"), genreName));
            }
        }
        return books;
    }

    /**
     * Adds a book together with its authors and genres in ONE transaction,
     * as the user who is logged in.
     * <p>
     * A new book means inserts into several tables: T_Book, T_Book_Genre, T_Book_Author
     * (and maybe T_Author / T_Genre). Either all of them should be saved, or none.
     * So we turn off autoCommit, do all inserts, and commit at the end.
     * If anything goes wrong in between, we call rollback, so we don't get a half
     * saved book, for example a book without its authors.
     * In finally we always turn autoCommit on again, so the next query works as usual.
     *
     * @param book the book to add, with its authors and genres
     * @return the id (bno) the database gave the new book
     * @throws InsertException if nobody is logged in, or something fails (then nothing is saved)
     */
    @Override
    public synchronized int addBook(Book book) throws InsertException {
        if (currentUser == null) {
            throw new InsertException("You must be logged in to add a book.");
        }
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = "INSERT INTO library.t_book (title, publish_date, isbn, added_by) VALUES (?, ?, ?, ?)";
        try {
            connection.setAutoCommit(false);   // start of the transaction

            int newId;
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, book.getTitle());
                ps.setDate(2, Date.valueOf(book.getPublished()));   // LocalDate -> java.sql.Date
                ps.setString(3, book.getIsbn());
                ps.setInt(4, currentUser.getUserId());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {       // get the generated bno back
                    if (!keys.next()) {
                        throw new SQLException("insert succeeded but no key returned");
                    }
                    newId = keys.getInt(1);
                }
            }
            addGenresToBook(newId, book.getGenres());
            addAuthorsToBook(newId, book.getAuthors());

            connection.commit();               // end of the transaction, everything is saved
            return newId;

        } catch (Exception e) {
            // Exception and not only SQLException: also a NullPointerException
            // (for example a missing date) must not leave a half saved book
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();
            }
            throw new InsertException("addBook failed for: " + book.getTitle(), e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException autoCommitEx) {
                autoCommitEx.printStackTrace();
            }
        }
    }

    /**
     * Links authors to a book. Called from addBook, inside its transaction,
     * so this method does not commit or roll back by itself.
     * An author from the database (id > 0) is linked directly. Otherwise we look for
     * an author with the same name, and insert a new author if there is none.
     *
     * @param id      the bno of the new book
     * @param authors the authors of the book
     */
    private void addAuthorsToBook(int id, List<Author> authors) throws SQLException
    {
        if (authors == null || authors.isEmpty()) return;

        String findAuthor  = "SELECT ano FROM library.t_author WHERE name = ?";
        String insertAuthor = "INSERT INTO library.t_author (name, dob, added_by) VALUES (?, ?, ?)";
        String linkBook    = "INSERT INTO library.t_book_author (bno, ano) VALUES (?, ?) ON CONFLICT DO NOTHING";

        for (Author author : authors) {
            if (author.getAuthorName() == null || author.getAuthorName().isBlank()) continue;

            Integer ano = author.getAuthorId() > 0 ? author.getAuthorId() : null;   // known author from the db
            if (ano == null) {
                try (PreparedStatement ps = connection.prepareStatement(findAuthor)) {   // reuse existing author
                    ps.setString(1, author.getAuthorName());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) ano = rs.getInt(1);
                    }
                }
            }
            if (ano == null) {                                                       // create new author
                try (PreparedStatement ps = connection.prepareStatement(insertAuthor, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, author.getAuthorName());
                    ps.setDate(2, Date.valueOf(author.getDateOfBirth()));
                    ps.setInt(3, currentUser.getUserId());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) ano = keys.getInt(1);
                    }
                }
            }
            if (ano != null) {                                                       // link book <-> author
                try (PreparedStatement ps = connection.prepareStatement(linkBook)) {
                    ps.setInt(1, id);
                    ps.setInt(2, ano);
                    ps.executeUpdate();
                }
            }
        }
    }

    /**
     * Links genres to a book. Called from addBook, inside its transaction,
     * so this method does not commit or roll back by itself.
     * A genre from the database (id > 0) is linked directly. Otherwise we look for
     * a genre with the same name, and insert a new genre if there is none.
     *
     * @param id     the bno of the new book
     * @param genres the genres of the book
     */
    private void addGenresToBook(int id, List<Genre> genres) throws SQLException
    {
        if (genres == null || genres.isEmpty()) return;

        String findGenre   = "SELECT gno FROM library.t_genre WHERE genre_name = ?";
        String insertGenre = "INSERT INTO library.t_genre (genre_name) VALUES (?) RETURNING gno";
        String linkBook    = "INSERT INTO library.t_book_genre (bno, gno) VALUES (?, ?) ON CONFLICT DO NOTHING";

        for (Genre genre : genres) {
            if (genre== null || genre.getGenreName() == null || genre.getGenreName().isBlank()) continue;

            Integer gno = genre.getGenreId() > 0 ? genre.getGenreId() : null;
            if (gno == null) {
                try (PreparedStatement ps = connection.prepareStatement(findGenre)) {
                    ps.setString(1, genre.getGenreName());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) gno = rs.getInt(1);
                    }
                }
            }
            if (gno == null) {
                try (PreparedStatement ps = connection.prepareStatement(insertGenre)) {
                    ps.setString(1, genre.getGenreName());
                    try (ResultSet rs = ps.executeQuery()) {                           // RETURNING gno
                        if (rs.next()) gno = rs.getInt(1);
                    }
                }
            }
            if (gno != null) {
                try (PreparedStatement ps = connection.prepareStatement(linkBook)) {
                    ps.setInt(1, id);
                    ps.setInt(2, gno);
                    ps.executeUpdate();
                }
            }
        }
    }

    /**
     * Adds a new author, as the user who is logged in.
     * This is a single INSERT, so no explicit transaction is needed.
     * @param author the new author, with name and birth date
     * @return the id (ano) the database gave the new author
     * @throws InsertException if nobody is logged in, or the insert fails
     */
    @Override
    public synchronized int addAuthor(Author author) throws InsertException {
        if (currentUser == null) {
            throw new InsertException("You must be logged in to add an author.");
        }
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = "INSERT INTO library.t_author (name, dob, added_by) VALUES (?, ?, ?) RETURNING ano";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, author.getAuthorName());
            ps.setDate(2, Date.valueOf(author.getDateOfBirth()));
            ps.setInt(3, currentUser.getUserId());

            try (ResultSet rs = ps.executeQuery()) {   // RETURNING ano gives one row
                rs.next();
                return rs.getInt("ano");
            }
        } catch (Exception e) {   // also a missing date (NullPointerException)
            throw new InsertException("addAuthor failed for: " + author.getAuthorName(), e);
        }
    }

    /**
     * Deletes a book in ONE transaction.
     * <p>
     * Other tables point to the book with foreign keys (T_Book_Author, T_Book_Genre,
     * T_User_Rating, T_Review). The database doesn't let us delete the book while
     * those rows exist, so we delete them first and the book last.
     * Either all of it is deleted or nothing: if something fails, we roll back.
     * The authors and genres themselves are kept, other books can use them.
     *
     * @param bookId the id (bno) of the book
     * @throws DeleteException if nobody is logged in, the book doesn't exist,
     *                         or something fails (then nothing is deleted)
     */
    @Override
    public synchronized void deleteBook(int bookId) throws DeleteException {
        if (currentUser == null) {
            throw new DeleteException("You must be logged in to delete a book.");
        }
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new DeleteException("error connecting to database: ",e);
        }
        // the order matters: the book itself must be last
        String[] tables = {"T_Review", "T_User_Rating", "T_Book_Genre", "T_Book_Author", "T_Book"};

        try {
            connection.setAutoCommit(false);   // start of the transaction

            int deletedBooks = 0;
            for (String table : tables) {
                // the table names are our own constants, only the id is a ? parameter
                String sql = "DELETE FROM library." + table + " WHERE bno = ?";
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setInt(1, bookId);
                    deletedBooks = ps.executeUpdate();   // the last one is T_Book
                }
            }
            if (deletedBooks == 0) {
                throw new SQLException("there is no book with id " + bookId);
            }

            connection.commit();               // end of the transaction
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();
            }
            throw new DeleteException("deleteBook failed: " + e.getMessage(), e);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException autoCommitEx) {
                autoCommitEx.printStackTrace();
            }
        }
    }

    /**
     * Saves a review of a book, written by the user who is logged in.
     * The date is set by the database (CURRENT_DATE = today).
     * @param book the book, only its id is used
     * @param text the text of the review
     * @throws InsertException if nobody is logged in, or the insert fails
     */
    @Override
    public synchronized void addReview(Book book, String text) throws InsertException {
        if (currentUser == null) {
            throw new InsertException("You must be logged in to write a review.");
        }
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = "INSERT INTO library.t_review (bno, uno, review_text, review_date) VALUES (?, ?, ?, CURRENT_DATE)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, book.getBookId());
            ps.setInt(2, currentUser.getUserId());
            ps.setString(3, text);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new InsertException("addReview failed for: " + book.getTitle(), e);
        }
    }

    /**
     * Returns all reviews of a book, oldest first. T_User is joined in,
     * so every Review knows the user who wrote it.
     * @param book the book, only its id is used
     * @return the reviews, empty list if there are none
     */
    @Override
    public synchronized List<Review> findReviewsByBook(Book book) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT rv.rno, rv.review_text, rv.review_date, u.uno, u.username, u.name
    FROM library.T_Review rv
    JOIN library.T_User u ON u.uno = rv.uno
    WHERE rv.bno = ?
    ORDER BY rv.review_date, rv.rno
    """;
        List<Review> reviews = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, book.getBookId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User writer = new User(rs.getInt("uno"), rs.getString("username"), rs.getString("name"));
                    reviews.add(new Review(rs.getInt("rno"), rs.getString("review_text"),
                            rs.getObject("review_date", LocalDate.class), writer));
                }
            }
        } catch (SQLException e) {
            throw new SelectException("findReviewsByBook failed for: " + book.getTitle(), e);
        }
        return reviews;
    }

    /**
     * Returns all authors, sorted by name. Used in the "Add book" dialog,
     * where the user picks the authors of the new book.
     * @return all authors, empty list if there are none
     */
    @Override
    public synchronized List<Author> getAllAuthors() throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = "SELECT ano, name, dob FROM library.T_Author ORDER BY name";
        List<Author> authors = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                authors.add(new Author(rs.getInt("ano"), rs.getString("name"),
                        rs.getObject("dob", LocalDate.class)));
            }
        } catch (SQLException e) {
            throw new SelectException("getAllAuthors failed", e);
        }
        return authors;
    }

    /**
     * Returns all genres, sorted by name. Used in the "Add book" dialog.
     * @return all genres, empty list if there are none
     */
    @Override
    public synchronized List<Genre> getAllGenres() throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = "SELECT gno, genre_name FROM library.T_Genre ORDER BY genre_name";
        List<Genre> genres = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                genres.add(new Genre(rs.getInt("gno"), rs.getString("genre_name")));
            }
        } catch (SQLException e) {
            throw new SelectException("getAllGenres failed", e);
        }
        return genres;
    }

    /**
     * The id of the user who is logged in, or -1 if nobody is.
     * No user has the id -1, so "my rating" is then always NULL.
     */
    private int currentUserId() {
        if (currentUser == null) {
            return -1;
        }
        return currentUser.getUserId();
    }

    /**
     * In a LIKE pattern, % and _ are wildcards. If the user types them we want to
     * search for the real characters, so we put a \ in front of them.
     */
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /**
     * Connects automatically if there is no open connection, so the user doesn't
     * have to choose "Connect to Db" in the menu first.
     */
    private void ensureConnected() throws SQLException {
        try {
            if (connection == null || connection.isClosed()) {
                connect();
            }
        } catch (ConnectionException e) {
            throw new SQLException("Not connected to the database", e);
        }
    }
}
