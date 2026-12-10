


CREATE USER "BOOKSDB_USER" WITH PASSWORD 'BOOKSDB_PASSWORD';

GRANT CONNECT ON DATABASE library_db TO "BOOKSDB_USER";


GRANT USAGE ON SCHEMA library TO "BOOKSDB_USER";

-- Only the rights the client application needs:
-- search books, add books/authors/genres, and delete books (with their links)
GRANT SELECT, INSERT ON library.T_Book, library.T_Author, library.T_Genre,
                        library.T_Book_Author, library.T_Book_Genre TO "BOOKSDB_USER";
GRANT DELETE ON library.T_Book, library.T_Book_Author, library.T_Book_Genre TO "BOOKSDB_USER";

-- rate a book (UPDATE is needed when the same user rates the same book again,
-- DELETE when the book is deleted)
GRANT SELECT, INSERT, UPDATE, DELETE ON library.T_User_Rating TO "BOOKSDB_USER";

-- write and read reviews (DELETE when the book is deleted)
GRANT SELECT, INSERT, DELETE ON library.T_Review TO "BOOKSDB_USER";

-- only read users (to check username and password at login)
GRANT SELECT ON library.T_User TO "BOOKSDB_USER";
