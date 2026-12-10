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
-- used by the client application for ratings (grade G has no login)
INSERT INTO T_User(name,dob) VALUES ('Guest',DATE '2000-01-01');


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,4 
FROM T_Book b, T_User u
WHERE b.title = '29 ganska tråkiga mackor'
  AND u.name = 'Eminem Rappareson';


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,5 
FROM T_Book b, T_User u
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND u.name = 'Hooba Stankgård';


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,2 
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

SET search_path TO library;

INSERT INTO T_Book(title, publish_date, isbn) VALUES
                                                  ('The Hunger Games 30: Fikapaus', NOW(), '978-0-000-10001-6'),
                                                  ('Harry Potter och den försvunna matlådan', NOW(), '978-0-000-10002-3'),
                                                  ('101 sätt att undvika ögonkontakt med sin granne', NOW(), '978-0-000-10003-0'),
                                                  ('Hur man förlorar en diskussion med en mikrovågsugn', NOW(), '978-0-000-10004-7'),
                                                  ('Kanelbullens mörka förflutna', NOW(), '978-0-000-10005-4'),
                                                  ('Svensk kollektivtrafik: sorgens fem faser', NOW(), '978-0-000-10006-1'),
                                                  ('Fem skäl till att din katt inte respekterar dig. Nummer tre är personlig!', NOW(), '978-0-000-10007-8'),
                                                  ('Den gamle mannen och parkeringsboten', NOW(), '978-0-000-10008-5'),
                                                  ('Jag gick till IKEA för en lampa och kom hem med ett nytt liv', NOW(), '978-0-000-10009-2'),
                                                  ('Hur man överlever ett grupparbete utan att bli efterlyst', NOW(), '978-0-000-10011-5'),
                                                  ('Poesi för människor som inte orkar läsa', NOW(), '978-0-000-10012-2'),
                                                  ('Mitt liv som en oöppnad burk tonfisk', NOW(), '978-0-000-10013-9'),
                                                  ('30 ännu tråkigare mackor: den efterlängtade uppföljaren', NOW(), '978-0-000-10014-6'),
                                                  ('PostgreSQL och andra orsaker till sömnbrist', NOW(), '978-0-000-10015-3');

INSERT INTO T_Author(name, dob) VALUES
                                    ('Bengt von Databas', DATE '1965-04-12'),
                                    ('Astrid Linuxgren', DATE '1978-09-21'),
                                    ('Karl Marx Johansson', DATE '1982-03-14'),
                                    ('Greta Transaktionsson', DATE '1991-11-08'),
                                    ('Hans Olof Ångestlund', DATE '1972-06-30'),
                                    ('Erik Eriksson Eriksson', DATE '1985-01-01'),
                                    ('Göran NULL Persson', DATE '1969-07-15'),
                                    ('Anders Andersson Andersson', DATE '1976-12-24');

INSERT INTO T_Genre(genre_name) VALUES
                                    ('Existential crisis'),
                                    ('Scandinavian social anxiety'),
                                    ('Unnecessary autobiography'),
                                    ('Public transport horror'),
                                    ('Academic trauma'),
                                    ('Kitchen philosophy'),
                                    ('Database-related suffering'),
                                    ('Psychological cooking');