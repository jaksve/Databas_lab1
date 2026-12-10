package se.kth.anderslm.booksdb.model;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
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
 */
public class BooksDbPostgreSQLImpl implements IBooksDb
{
    private String database = "library_db";
    private String serverURL = "jdbc:postgresql://localhost:5432/" + database + "?UseClientEnc=UTF8";
    // credentials are read from environment variables, never commit real passwords
    private String username = System.getenv().getOrDefault("BOOKSDB_USER", "postgres");
    private String password = System.getenv("BOOKSDB_PASSWORD");

    private Connection connection = null;

    /**
     * Opens a connection to the database, if we don't already have an open one.
     * @throws ConnectionException if the server can't be reached or the login is wrong
     */
    @Override
    public void connect() throws ConnectionException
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
    public void disconnect() throws ConnectionException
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
     * Rates a book. For grade G there is no login, so the rating is saved
     * for the user 'Guest' (created in populate_library_tables.sql).
     * T_User_Rating has the primary key (bno, uno), so a user can only have one
     * rating per book. If Guest has already rated the book, ON CONFLICT replaces
     * the old rating instead of failing.
     * This is a single statement, so no explicit transaction is needed.
     *
     * @param rating the rating, 1-5 (the database has a CHECK for this)
     * @param book   the book to rate, only its id is used
     * @throws InsertException if the insert fails, for example if the rating is not 1-5
     */
    @Override
    public void addRating(int rating, Book book) throws InsertException{
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = """
    INSERT INTO library.t_user_rating (bno, uno, rating)
    VALUES (?, (SELECT uno FROM library.t_user WHERE name = 'Guest'), ?)
    ON CONFLICT (bno, uno) DO UPDATE SET rating = EXCLUDED.rating
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, book.getBookId());
            ps.setInt(2, rating);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new InsertException("addRating failed for: " + book.getTitle(), e);
        }
    }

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
     * We also join in "my" rating of the book. In grade G there is no login, so "me"
     * is the user 'Guest' (see addRating). The primary key of T_User_Rating is
     * (bno, uno), so there is at most ONE such row per book, and the join doesn't
     * give us more rows. If I haven't rated the book, the rating is NULL.
     *
     * The search condition is in the WHERE part. For author and genre we use
     * "b.bno IN (subquery)". That way we first find WHICH books match, and then still
     * get ALL authors and genres of those books, not only the one that matched.
     * The rating search just uses my rating (r.rating) that is already joined in.
     *
     * The rows from the query are turned into Book objects by mapBooks().
     */

    /**
     * Finds books whose title contains the given text (not case sensitive).
     * @param title the text to search for
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public List<Book> findBooksByTitle(String title) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
           throw new SelectException("error connecting to database: ",e);
        }

        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno,
           r.rating AS my_rating
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    LEFT JOIN library.T_User_Rating r   ON r.bno = b.bno
                                       AND r.uno = (SELECT uno FROM library.T_User WHERE name = 'Guest')
    WHERE b.title ILIKE ? ESCAPE '\\'
    ORDER BY b.bno
    """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(title) + "%");   // substring match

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
    public List<Book> findBooksByIsbn(String isbn) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno,
           r.rating AS my_rating
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    LEFT JOIN library.T_User_Rating r   ON r.bno = b.bno
                                       AND r.uno = (SELECT uno FROM library.T_User WHERE name = 'Guest')
    WHERE b.isbn ILIKE ? ESCAPE '\\'
    ORDER BY b.bno
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(isbn) + "%");   // substring match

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
    public List<Book> findBooksByAuthor(String authorName) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno,
           r.rating AS my_rating
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    LEFT JOIN library.T_User_Rating r   ON r.bno = b.bno
                                       AND r.uno = (SELECT uno FROM library.T_User WHERE name = 'Guest')
    WHERE b.bno IN (
        SELECT ba2.bno
        FROM library.T_Book_Author ba2
        JOIN library.T_Author a2 ON a2.ano = ba2.ano
        WHERE a2.name ILIKE ? ESCAPE '\\'
    )
    ORDER BY b.bno
    """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(authorName) + "%");   // substring match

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
    public List<Book> findBooksByGenre(String genreName) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno,
           r.rating AS my_rating
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    LEFT JOIN library.T_User_Rating r   ON r.bno = b.bno
                                       AND r.uno = (SELECT uno FROM library.T_User WHERE name = 'Guest')
    WHERE b.bno IN (
        SELECT bg2.bno
        FROM library.T_Book_Genre bg2
        JOIN library.T_Genre g2 ON g2.gno = bg2.gno
        WHERE g2.genre_name ILIKE ? ESCAPE '\\'
    )
    ORDER BY b.bno
    """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(genreName) + "%");   // substring match

            try (ResultSet rs = ps.executeQuery()) {
                return mapBooks(rs);
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByGenre failed for: " + genreName, e);
        }
    }

    /**
     * Finds books that I (the current user) have given exactly this rating.
     * In grade G there is no login, so the current user is 'Guest'.
     * Ratings from other users are not searched.
     * @param rate the rating to search for (1-5)
     * @return the matching books with their authors and genres, empty list if none
     */
    @Override
    public List<Book> findBooksByRating(int rate) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno,
           r.rating AS my_rating
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    LEFT JOIN library.T_User_Rating r   ON r.bno = b.bno
                                       AND r.uno = (SELECT uno FROM library.T_User WHERE name = 'Guest')
    WHERE r.rating = ?
    ORDER BY b.bno
    """;

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, rate);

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
     *       because two different books could have the same ISBN in our table.</li>
     *   <li>add the author and genre on the row to that book. Book.addAuthor and
     *       Book.addGenre skip an author/genre the book already has, so the
     *       repeated values on the other rows are not added twice.</li>
     * </ol>
     * If the author or genre on a row is NULL (the book has none, LEFT JOIN), nothing
     * is added, so the book just gets an empty list.
     *
     * @param rs the result of a search query, with the columns used in the search methods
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
                books.add(book);
            }

            String authorName = rs.getString("author_name");
            if (authorName != null) {
                book.addAuthor(new Author(rs.getInt("ano"), authorName,
                        rs.getObject("dob", LocalDate.class)));
            }

            String genreName = rs.getString("genre_name");
            if (genreName != null) {
                book.addGenre(new Genre(rs.getInt("gno"), genreName));
            }
        }
        return books;
    }

    /**
     * Adds a book together with its authors and genres in ONE transaction.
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
     * @throws InsertException if something fails (then nothing is saved)
     */
    @Override
    public int addBook(Book book) throws InsertException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = "INSERT INTO library.t_book (title, publish_date, isbn) VALUES (?, ?, ?)";
        try {
            connection.setAutoCommit(false);   // start of the transaction

            int newId;
            try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, book.getTitle());
                ps.setDate(2, Date.valueOf(book.getPublished()));   // LocalDate -> java.sql.Date
                ps.setString(3, book.getIsbn());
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
        String insertAuthor = "INSERT INTO library.t_author (name, dob) VALUES (?, ?)";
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
     * Not implemented yet, deleting books is part of grade VG.
     */
    @Override
    public void deleteBook(int bookId) {
        // Not implemented for G
    }

    /**
     * Returns all authors, sorted by name. Used in the "Add book" dialog,
     * where the user picks the authors of the new book.
     * @return all authors, empty list if there are none
     */
    @Override
    public List<Author> getAllAuthors() throws SelectException {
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
    public List<Genre> getAllGenres() throws SelectException {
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
