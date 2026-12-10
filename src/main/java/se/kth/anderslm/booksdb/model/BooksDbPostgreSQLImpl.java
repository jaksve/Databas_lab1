package se.kth.anderslm.booksdb.model;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Implementation of IBooksDb for a PostgreSQL database, using JDBC.
 * All filtering is done in the database with PreparedStatements.
 * Every statement and result set is closed with try-with-resources.
 */
public class BooksDbPostgreSQLImpl implements IBooksDb
{
    private String database = "library_db";
    private String serverURL = "jdbc:postgresql://localhost:5432/" + database + "?UseClientEnc=UTF8";
    // credentials are read from environment variables, never commit real passwords
    private String username = System.getenv().getOrDefault("BOOKSDB_USER", "postgres");
    private String password = System.getenv("BOOKSDB_PASSWORD");

    private Connection connection = null;

    @Override
    public void connect() throws ConnectionException
    {
        try
        {
            if (connection == null || connection.isClosed())
             {
                 connection = DriverManager.getConnection(serverURL,username,password);

               System.out.println(connection.toString());
             }
        }

        catch (SQLException e)
        {
            throw new ConnectionException("Can't connect to server.", e); }

    }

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
     * If Guest has already rated the book, the old rating is replaced.
     * This is a single statement, so no explicit transaction is needed.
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

    @Override
    public List<Book> findBooksByTitle(String title) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
           throw new SelectException("error connecting to database: ",e);
        }

        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    WHERE b.title ILIKE ? ESCAPE '\\'
    ORDER BY b.bno
    """;

        List<Book> books = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(title) + "%");   // substring match, parameter bound safely

            try (ResultSet rs = ps.executeQuery()) {           // <-- no argument here
                while (rs.next()) {                            // <-- advance row by row
                    int bno = rs.getInt("bno");
                    String isbn = rs.getString("isbn");
                    String bTitle = rs.getString("title");
                    LocalDate publishDate = rs.getDate("publish_date").toLocalDate();
                    LocalDate dob = rs.getObject("dob", LocalDate.class);
                    int authorId = rs.getInt("ano");
                    String authorName = rs.getString("author_name");
                    int genreId = rs.getInt("gno");
                    String genreName = rs.getString("genre_name");
                    Author author =new Author(authorId,authorName,dob);
                    Genre genre = new Genre(genreId,genreName);
                    boolean contained = false;
                    for (Book b : books) {
                        if (isbn.equals(b.getIsbn())) {
                            contained = true;
                            if(authorName != null && !b.hasAuthor(author))
                                b.addAuthor(author);
                            if(genreName != null && !b.hasGenre(genre))
                                b.addGenre(genre);
                        }
                    }
                    if (!contained) {
                        List<Author> authorList;
                        List<Genre> genreList;
                        if (genre.getGenreName() != null)
                        {genreList = List.of(genre);} else {genreList = Collections.emptyList();}
                        if (author.getAuthorName() != null)
                        {authorList = List.of(author);} else {authorList = Collections.emptyList();}

                        books.add(new Book(
                                rs.getInt("bno"),
                                rs.getString("isbn"),
                                rs.getString("title"),
                                rs.getDate("publish_date").toLocalDate(),
                                authorList,genreList));                       // authors, if you load them
                    }
                }
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByTitle failed for: " + title, e);
        }
        return books;                                          // actually return the results
    }


    @Override
    public List<Book> findBooksByIsbn(String isbn) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    WHERE b.isbn ILIKE ? ESCAPE '\\'
    ORDER BY b.bno
    """;
        List<Book> books = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(isbn) + "%");   // substring match, parameter bound safely

            try (ResultSet rs = ps.executeQuery()) {           // <-- no argument here
                while (rs.next()) {                            // <-- advance row by row
                    int bno = rs.getInt("bno");
                    String bisbn = rs.getString("isbn");
                    String Title = rs.getString("title");
                    LocalDate publishDate = rs.getDate("publish_date").toLocalDate();
                    LocalDate dob = rs.getObject("dob", LocalDate.class);
                    int authorId = rs.getInt("ano");
                    String authorName = rs.getString("author_name");
                    int genreId = rs.getInt("gno");
                    String genreName = rs.getString("genre_name");
                    Author author =new Author(authorId,authorName,dob);
                    Genre genre = new Genre(genreId,genreName);

                    boolean contained = false;
                    for (Book b : books) {
                        if (bisbn.equals(b.getIsbn())) {
                            contained = true;
                            if(authorName != null && !b.hasAuthor(author))
                                b.addAuthor(author);
                            if(genreName != null && !b.hasGenre(genre))
                                b.addGenre(genre);
                        }
                    }
                    if (!contained) {
                        List<Author> authorList;
                        List<Genre> genreList;
                        if (genreName != null)
                        {genreList = List.of(genre);} else {genreList = Collections.emptyList();}
                        if (authorName != null)
                        {authorList = List.of(author);} else {authorList = Collections.emptyList();}
                        books.add(new Book(
                                rs.getInt("bno"),
                                rs.getString("isbn"),
                                rs.getString("title"),
                                rs.getDate("publish_date").toLocalDate(),
                                authorList, genreList));                       // authors, if you load them
                    }
                }
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByIsbn failed for: " + isbn, e);
        }
        return books;                                          // actually return the results
    }
    @Override
    public List<Book> findBooksByAuthor(String authorName) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    WHERE b.bno IN (
        SELECT ba2.bno
        FROM library.T_Book_Author ba2
        JOIN library.T_Author a2 ON a2.ano = ba2.ano
        WHERE a2.name ILIKE ? ESCAPE '\\'
    )
    ORDER BY b.bno
    """;

        List<Book> books = new ArrayList<>();

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, "%" + escapeLike(authorName) + "%");   // substring match, parameter bound safely

            try (ResultSet rs = ps.executeQuery()) {           // <-- no argument here
                while (rs.next()) {                            // <-- advance row by row
                    int bno = rs.getInt("bno");
                    String isbn = rs.getString("isbn");
                    String bTitle = rs.getString("title");

                    LocalDate publishDate = rs.getObject("publish_date",LocalDate.class);
                    LocalDate dob = rs.getObject("dob", LocalDate.class);

                    int authorId = rs.getInt("ano");
                    String aName = rs.getString("author_name");
                    int genreId = rs.getInt("gno");
                    String genreName = rs.getString("genre_name");
                    Author author = new Author(authorId, aName, dob);
                    Genre genre = new Genre(genreId, genreName);

                    boolean contained = false;
                    for (Book b : books) {
                        if (isbn.equals(b.getIsbn())) {
                            contained = true;
                            if (aName != null && !b.hasAuthor(author))
                                b.addAuthor(author);
                            if (genreName != null && !b.hasGenre(genre))
                                b.addGenre(genre);
                        }
                    }
                    if (!contained) {
                        List<Author> authorList;
                        List<Genre> genreList;
                        if (aName != null)
                        {authorList = List.of(author);} else {authorList = Collections.emptyList();}
                        if (genreName != null)
                        {genreList = List.of(genre);} else {genreList = Collections.emptyList();}

                        books.add(new Book(
                                rs.getInt("bno"),
                                rs.getString("isbn"),
                                rs.getString("title"),
                                rs.getDate("publish_date").toLocalDate(),
                                authorList, genreList));
                    }
                }
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByAuthor failed for: " + authorName, e);
        }
        return books;
    }

    @Override
    public List<Book> findBooksByGenre(String genreName) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    WHERE b.bno IN (
        SELECT bg2.bno
        FROM library.T_Book_Genre bg2
        JOIN library.T_Genre g2 ON g2.gno = bg2.gno
        WHERE g2.genre_name ILIKE ? ESCAPE '\\'
    )
    ORDER BY b.bno
    """;
        List<Book> books = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + escapeLike(genreName) + "%");   // substring match, parameter bound safely

            try (ResultSet rs = ps.executeQuery()) {           // <-- no argument here
                while (rs.next()) {                            // <-- advance row by row
                    int bno = rs.getInt("bno");
                    String isbn = rs.getString("isbn");
                    String bTitle = rs.getString("title");
                    LocalDate publishDate = rs.getDate("publish_date").toLocalDate();
                    LocalDate dob = rs.getObject("dob", LocalDate.class);
                    int authorId = rs.getInt("ano");
                    String authorName = rs.getString("author_name");
                    int genreId = rs.getInt("gno");
                    String gName = rs.getString("genre_name");
                    Author author = new Author(authorId, authorName, dob);
                    Genre genre = new Genre(genreId, gName);
                    boolean contained = false;
                    for (Book b : books) {
                        if (isbn.equals(b.getIsbn())) {
                            contained = true;
                            if (authorName != null && !b.hasAuthor(author))
                                b.addAuthor(author);
                            if (gName != null && !b.hasGenre(genre))
                                b.addGenre(genre);
                        }
                    }
                    if (!contained) {
                        List<Author> authorList;
                        List<Genre> genreList;
                        if (authorName != null) {
                            authorList = List.of(author);
                        } else {
                            authorList = Collections.emptyList();
                        }
                        if (gName != null) {
                            genreList = List.of(genre);
                        } else {
                            genreList = Collections.emptyList();
                        }

                        books.add(new Book(
                                rs.getInt("bno"),
                                rs.getString("isbn"),
                                rs.getString("title"),
                                rs.getDate("publish_date").toLocalDate(),
                                authorList, genreList));
                    }
                }
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByGenre failed for: " + genreName, e);
        }
        return books;
    }

    @Override
    public List<Book> findBooksByRating(int rate) throws SelectException {
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new SelectException("error connecting to database: ",e);
        }
        String sql = """
    SELECT b.bno, b.isbn, b.title, b.publish_date, a.name AS author_name, g.genre_name, a.ano,a.dob,g.gno
    FROM library.T_Book b
    LEFT JOIN library.T_Book_Author ba ON ba.bno = b.bno
    LEFT JOIN library.T_Author a        ON a.ano = ba.ano
    LEFT JOIN library.T_Book_Genre bg   ON bg.bno = b.bno
    LEFT JOIN library.T_Genre g          ON g.gno = bg.gno
    WHERE b.bno IN (
        SELECT ur2.bno
        FROM library.T_User_Rating ur2
        where ur2.rating = ?
    )
    ORDER BY b.bno
    """;

        List<Book> books = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, rate);   // substring match, parameter bound safely

            try (ResultSet rs = ps.executeQuery()) {           // <-- no argument here
                while (rs.next()) {                            // <-- advance row by row
                    int bno = rs.getInt("bno");
                    String isbn = rs.getString("isbn");
                    String bTitle = rs.getString("title");
                    LocalDate publishDate = rs.getDate("publish_date").toLocalDate();
                    LocalDate dob = rs.getObject("dob", LocalDate.class);
                    int authorId = rs.getInt("ano");
                    String authorName = rs.getString("author_name");
                    int genreId = rs.getInt("gno");
                    String gName = rs.getString("genre_name");
                    Author author = new Author(authorId, authorName, dob);
                    Genre genre = new Genre(genreId, gName);
                    boolean contained = false;
                    for (Book b : books) {
                        if (isbn.equals(b.getIsbn())) {
                            contained = true;
                            if (authorName != null && !b.hasAuthor(author))
                                b.addAuthor(author);
                            if (gName != null && !b.hasGenre(genre))
                                b.addGenre(genre);
                        }
                    }
                    if (!contained) {
                        List<Author> authorList;
                        List<Genre> genreList;
                        if (authorName != null) {
                            authorList = List.of(author);
                        } else {
                            authorList = Collections.emptyList();
                        }
                        if (gName != null) {
                            genreList = List.of(genre);
                        } else {
                            genreList = Collections.emptyList();
                        }

                        books.add(new Book(
                                rs.getInt("bno"),
                                rs.getString("isbn"),
                                rs.getString("title"),
                                rs.getDate("publish_date").toLocalDate(),
                                authorList, genreList));
                    }
                }
            }
        } catch (SQLException e) {
            throw new SelectException("findBooksByRating failed for: " + rate, e);
        }
        return books;
    }

    /**
     * Adds a book together with its authors and genres in ONE transaction.
     * If anything goes wrong, everything is rolled back.
     * @return the id (bno) of the new book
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
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            connection.setAutoCommit(false);

            ps.setString(1, book.getTitle());
            ps.setDate(2, Date.valueOf(book.getPublished()));   // LocalDate -> java.sql.Date
            ps.setString(3, book.getIsbn());
            ps.executeUpdate();

            int newId;
            try (ResultSet keys = ps.getGeneratedKeys()) {       // get the generated bno back
                if (!keys.next()) {
                    throw new SQLException("insert succeeded but no key returned");
                }
                newId = keys.getInt(1);
            }
            addGenresToBook(newId, book.getGenres());
            addAuthorsToBook(newId, book.getAuthors());
            connection.commit();
            connection.setAutoCommit(true);
            return newId;

        } catch (SQLException e) {
            try {
                connection.rollback();
                connection.setAutoCommit(true);
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();   // or: e.addSuppressed(rollbackEx);
            }
            throw new InsertException("addBook failed for: " + book.getTitle(), e);
        }
    }

    /**
     * Links authors to a book. Called from addBook, inside its transaction,
     * so this method does not commit or roll back by itself.
     * An author that is not in the database yet is inserted.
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
     * A genre that is not in the database yet is inserted.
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

    @Override
    public void deleteBook(int bookId) {
        String sql = "DELETE FROM library.T_Book WHERE bno = "+bookId;
        //Not implemented for G

    }

    /**
     * Returns all authors, used in the "Add book" dialog.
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
     * Returns all genres, used in the "Add book" dialog.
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

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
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
