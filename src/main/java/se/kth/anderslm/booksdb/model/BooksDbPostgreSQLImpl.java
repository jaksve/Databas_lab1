package se.kth.anderslm.booksdb.model;
import se.kth.anderslm.booksdb.model.exceptions.ConnectionException;
import se.kth.anderslm.booksdb.model.exceptions.InsertException;
import se.kth.anderslm.booksdb.model.exceptions.SelectException;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BooksDbPostgreSQLImpl implements IBooksDb
{
    private String database = "library_db";
    private String serverURL = "jdbc:postgresql://localhost:5432/" + database + "?UseClientEnc=UTF8";
    // credentials are read from environment variables, never commit real passwords
    private String username = System.getenv().getOrDefault("BOOKSDB_USER", "postgres");
    private String password = System.getenv("BOOKSDB_PASSWORD");

    private Connection connection = null;
    private Object system;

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
                e.printStackTrace();
             new ConnectionException("Can't connect to server.", e); }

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

    @Override
    public void addRating(int rating, Book book) throws InsertException{
        try {
            ensureConnected();
        } catch (SQLException e)
        {
            throw new InsertException("error connecting to database: ",e);
        }
        String sql = "INSERT INTO library.t_user_rating (bno,uno,rating) VALUES (?, 4, ?)"; //default user (uno = 4) hardcoded.
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            connection.setAutoCommit(false);
            ps.setInt(1, book.getBookId());
            ps.setInt(2, rating);   // LocalDate -> java.sql.Date
            ps.executeUpdate();
            connection.commit();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            try {
                connection.rollback();
                connection.setAutoCommit(true);
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();   // or: e.addSuppressed(rollbackEx);
            }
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
                    System.out.println(author.getAuthorName());
                    boolean contained = false;
                    for (Book b : books) {
                        if (isbn.equals(b.getIsbn())) {
                            contained = true;
                            if(!b.hasAuthor(author))
                                b.addAuthor(author);
                            if(!b.hasGenre(genre))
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
                    if (genre == null)
                        System.out.println("genre is null");
                    for (Book b : books) {
                        if (isbn.equals(b.getIsbn())) {
                            contained = true;
                            if(author != null && !b.hasAuthor(author))
                                b.addAuthor(author);
                            if(genre != null &&!b.hasGenre(genre))
                                b.addGenre(genre);
                        }
                    }
                    if (!contained) {
                        List<Author> authorList;
                        List<Genre> genreList;
                        if (genre != null)
                        {genreList = List.of(genre);} else {genreList = Collections.emptyList();}
                        if (genre != null)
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
    LEFT JOIN library.T_User_Rating ur  ON ur.bno = b.bno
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
            throw new SelectException("findBooksByGenre failed for: " + rate, e);
        }
        return books;
    }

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

            try (ResultSet keys = ps.getGeneratedKeys()) {       // get the generated bno back
                if (keys.next()) {
                    //get

                    int newId = keys.getInt(1);
                    addGenresToBook(newId, book.getGenres());
                    addAuthorsToBook(newId,book.getAuthors());
                    connection.commit();
                    connection.setAutoCommit(true);
                    return newId;
                }
            }
                throw new InsertException("insert succeeded but no key returned");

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
    public void addAuthorsToBook(int id, List<Author> authors ) throws  InsertException
    {
        try {
            ensureConnected();
        } catch (SQLException e) {
            throw new InsertException("error connecting to database: ", e);
        }
        if (authors == null || authors.isEmpty()) return;

        String findAuthor  = "SELECT ano FROM library.t_author WHERE name = ?";
        String insertAuthor = "INSERT INTO library.t_author (name, dob) VALUES (?, ?)";
        String linkBook    = "INSERT INTO library.t_book_author (bno, ano) VALUES (?, ?) ON CONFLICT DO NOTHING";

        try {
            connection.setAutoCommit(false);
            for (Author author : authors) {
                if (author.getAuthorName() == null || author.getAuthorName().isBlank()) continue;

                Integer ano = null;
                try (PreparedStatement ps = connection.prepareStatement(findAuthor)) {   // reuse existing author
                    ps.setString(1, author.getAuthorName());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) ano = rs.getInt(1);
                    }
                }
                if (ano == null) {                                                       // create new author
                    try (PreparedStatement ps = connection.prepareStatement(insertAuthor, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, author.getAuthorName());
                        ps.setDate(2, Date.valueOf(author.getDateOfBirth()));  // see note: dob is NOT NULL but we only have a name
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
            connection.commit();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            try {
                connection.rollback();
                connection.setAutoCommit(true);
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();   // or: e.addSuppressed(rollbackEx);
            }
            throw new InsertException("addAuthorsToBook failed for book id " + id, e);
        }
    }

    public void addGenresToBook(int id, List<Genre> genres) throws InsertException
    {
        try {
            ensureConnected();
        } catch (SQLException e) {
            throw new InsertException("error connecting to database: ", e);
        }
        if (genres == null || genres.isEmpty()) return;

        String findGenre   = "SELECT gno FROM library.t_genre WHERE genre_name = ?";
        String insertGenre = "INSERT INTO library.t_genre (genre_name) VALUES (?) RETURNING gno";
        String linkBook    = "INSERT INTO library.t_book_genre (bno, gno) VALUES (?, ?) ON CONFLICT DO NOTHING";


        try {
            connection.setAutoCommit(false);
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
            connection.commit();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            try {
                connection.rollback();
                connection.setAutoCommit(true);
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();   // or: e.addSuppressed(rollbackEx);
            }
            e.printStackTrace();
            throw new InsertException("addGenresToBook failed for book id " + id, e);
        }
    }

    @Override
    public void deleteBook(int bookId) {
        String sql = "DELETE FROM library.T_Book WHERE bno = "+bookId;
        //Not implemented for G

    }

    @Override
    public List<Author> getAllAuthors() throws SelectException {
        return List.of();
    }

    @Override
    public List<Genre> getAllGenres() throws SelectException {
        return List.of();
    }

    @Override
    public void rateBook(int bookId, int userId, int rating) throws InsertException {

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
