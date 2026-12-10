


CREATE USER "BOOKSDB_USER" WITH PASSWORD 'BOOKSDB_PASSWORD';

GRANT CONNECT ON DATABASE library_db TO "BOOKSDB_USER";


GRANT USAGE ON SCHEMA library TO "BOOKSDB_USER";

-- Only the rights the client application needs (grade G):
-- search books and add books with authors and genres
GRANT SELECT, INSERT ON library.T_Book, library.T_Author, library.T_Genre,
                        library.T_Book_Author, library.T_Book_Genre TO "BOOKSDB_USER";

-- rate a book (UPDATE is needed when the same user rates the same book again)
GRANT SELECT, INSERT, UPDATE ON library.T_User_Rating TO "BOOKSDB_USER";

-- only read users (to find the 'Guest' user)
GRANT SELECT ON library.T_User TO "BOOKSDB_USER";
