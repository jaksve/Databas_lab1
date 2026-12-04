SET search_path TO library;

INSERT INTO T_Book(title,publish_date,isbn) VALUES ('psykologi för hundar',NOW(),'978-0-306-40615-7');
INSERT INTO T_Book(title,publish_date,isbn) VALUES ('Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!',NOW(),'928-0-306-40615-7');
INSERT INTO T_Book(title,publish_date,isbn) VALUES ('29 ganska tråkiga mackor',NOW(),'938-0-306-40615-7');
INSERT INTO T_Book(title,publish_date,isbn) VALUES ('The Hunger Games 29: Lunchdags',NOW(),'958-0-306-40615-7');

INSERT INTO T_Author(name,dob) VALUES ('Geordie Greep',DATE '1970-02-03');
INSERT INTO T_Author(name,dob) VALUES ('Karl Ove Knausgård',DATE '1969-12-06');
INSERT INTO T_Author(name,dob) VALUES ('Sigmund Helge',DATE '1970-02-03');
INSERT INTO T_Author(name,dob) VALUES ('Lisa Godzilla Hårddisksson',DATE '1970-02-03');

INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = 'psykologi för hundar'
  AND a.name = 'Lisa Godzilla Hårddisksson';


INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND a.name = 'Sigmund Helge';


INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = '29 ganska tråkiga mackor'
  AND a.name = 'Geordie Greep';


INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND a.name = 'Karl Ove Knausgård';




INSERT INTO T_User(name,dob) VALUES ('Hooba Stankgård',DATE '1970-02-03');
INSERT INTO T_User(name,dob) VALUES ('Eminem Rappareson',DATE '1970-02-03');
INSERT INTO T_User(name,dob) VALUES ('Kjell Attack',DATE '1970-02-03');


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,40 
FROM T_Book b, T_User u
WHERE b.title = '29 ganska tråkiga mackor'
  AND u.name = 'Eminem Rappareson';


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,40 
FROM T_Book b, T_User u
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND u.name = 'Hooba Stankgård';


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,40 
FROM T_Book b, T_User u
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND u.name = 'Eminem Rappareson';




INSERT INTO T_Genre(genre_name) VALUES ('Psychological horror');
INSERT INTO T_Genre(genre_name) VALUES ('Romance-Thriller-Slice-Of-Life-Horror-Core');
INSERT INTO T_Genre(genre_name) VALUES ('Dungeon Novel');
INSERT INTO T_Genre(genre_name) VALUES ('Poetry');
INSERT INTO T_Genre(genre_name) VALUES ('Wordless Poetry');
INSERT INTO T_Genre(genre_name) VALUES ('Cooking');



INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND g.genre_name = 'Cooking';


INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND g.genre_name = 'Psychological horror';


INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'psykologi för hundar'
  AND g.genre_name = 'Wordless Poetry';

INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = '29 ganska tråkiga mackor'
  AND g.genre_name = 'Dungeon Novel';

INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND g.genre_name = 'Romance-Thriller-Slice-Of-Life-Horror-Core';
